import * as path from "node:path";
import { fileURLToPath } from "node:url";
import * as cdk from "aws-cdk-lib";
import * as apigateway from "aws-cdk-lib/aws-apigateway";
import * as budgets from "aws-cdk-lib/aws-budgets";
import * as cloudwatch from "aws-cdk-lib/aws-cloudwatch";
import * as cognito from "aws-cdk-lib/aws-cognito";
import * as cr from "aws-cdk-lib/custom-resources";
import * as ec2 from "aws-cdk-lib/aws-ec2";
import * as iam from "aws-cdk-lib/aws-iam";
import * as kms from "aws-cdk-lib/aws-kms";
import * as lambda from "aws-cdk-lib/aws-lambda";
import * as lambdaNodejs from "aws-cdk-lib/aws-lambda-nodejs";
import * as logs from "aws-cdk-lib/aws-logs";
import * as rds from "aws-cdk-lib/aws-rds";
import * as ssm from "aws-cdk-lib/aws-ssm";
import type { Construct } from "constructs";
import {
  APPLICATION_ID,
  CHAMEY_REGION,
  STAGE1_LAMBDA_ENV,
  budgetAlertEmail,
  budgetThresholds,
} from "./stage1-config.js";
import { addMediaPlane } from "./media-plane.js";

const currentDir = path.dirname(fileURLToPath(import.meta.url));

export class ChameyTestStack extends cdk.Stack {
  public readonly apiUrl: cdk.CfnOutput;
  public readonly userPoolId: cdk.CfnOutput;

  constructor(scope: Construct, id: string, props?: cdk.StackProps) {
    super(scope, id, props);

    const dataKey = new kms.Key(this, "DataKey", {
      enableKeyRotation: true,
      description: "Chamey test data encryption key",
      // Test is non-prod: destroy the key on rollback/delete. The alias is omitted
      // so a leftover alias/chamey-test-data from a RETAIN rollback cannot block retry.
      removalPolicy: cdk.RemovalPolicy.DESTROY,
      pendingWindow: cdk.Duration.days(7),
    });

    dataKey.addToResourcePolicy(
      new iam.PolicyStatement({
        sid: "AllowCloudWatchLogs",
        principals: [new iam.ServicePrincipal(`logs.${this.region}.amazonaws.com`)],
        actions: [
          "kms:Encrypt*",
          "kms:Decrypt*",
          "kms:ReEncrypt*",
          "kms:GenerateDataKey*",
          "kms:Describe*",
        ],
        resources: ["*"],
        conditions: {
          ArnLike: {
            "kms:EncryptionContext:aws:logs:arn": `arn:aws:logs:${this.region}:${this.account}:log-group:*`,
          },
        },
      }),
    );

    const vpc = new ec2.Vpc(this, "Vpc", {
      ipAddresses: ec2.IpAddresses.cidr("10.40.0.0/16"),
      maxAzs: 2,
      natGateways: 0,
      subnetConfiguration: [
        {
          name: "isolated",
          subnetType: ec2.SubnetType.PRIVATE_ISOLATED,
          cidrMask: 24,
        },
      ],
    });

    const dbSecurityGroup = new ec2.SecurityGroup(this, "AuroraSg", {
      vpc,
      description: "Chamey test Aurora",
      allowAllOutbound: false,
    });

    const aurora = new rds.DatabaseCluster(this, "Aurora", {
      engine: rds.DatabaseClusterEngine.auroraPostgres({
        version: rds.AuroraPostgresEngineVersion.of("16.16", "16"),
      }),
      credentials: rds.Credentials.fromGeneratedSecret("chamey_admin", {
        encryptionKey: dataKey,
      }),
      defaultDatabaseName: "chamey",
      writer: rds.ClusterInstance.serverlessV2("writer", {
        publiclyAccessible: false,
      }),
      serverlessV2MinCapacity: 0.5,
      serverlessV2MaxCapacity: 2,
      vpc,
      vpcSubnets: { subnetType: ec2.SubnetType.PRIVATE_ISOLATED },
      securityGroups: [dbSecurityGroup],
      storageEncrypted: true,
      storageEncryptionKey: dataKey,
      backup: { retention: cdk.Duration.days(7) },
      deletionProtection: false,
      removalPolicy: cdk.RemovalPolicy.SNAPSHOT,
      cloudwatchLogsExports: ["postgresql"],
      iamAuthentication: true,
    });

    const userPool = new cognito.UserPool(this, "UserPool", {
      userPoolName: "chamey-test",
      selfSignUpEnabled: true,
      signInAliases: { email: true, username: true },
      autoVerify: { email: true },
      standardAttributes: {
        email: { required: true, mutable: true },
      },
      passwordPolicy: {
        minLength: 10,
        requireLowercase: true,
        requireUppercase: false,
        requireDigits: true,
        requireSymbols: false,
        tempPasswordValidity: cdk.Duration.days(3),
      },
      accountRecovery: cognito.AccountRecovery.EMAIL_ONLY,
      mfa: cognito.Mfa.OPTIONAL,
      mfaSecondFactor: { sms: false, otp: true },
      removalPolicy: cdk.RemovalPolicy.RETAIN,
      deletionProtection: true,
    });

    const userPoolClient = userPool.addClient("AndroidClient", {
      userPoolClientName: "chamey-android-test",
      authFlows: {
        userPassword: true,
        userSrp: true,
      },
      preventUserExistenceErrors: true,
      accessTokenValidity: cdk.Duration.minutes(60),
      refreshTokenValidity: cdk.Duration.days(30),
      enableTokenRevocation: true,
    });

    // Stage 1 VPC has only isolated subnets and natGateways: 0. Interface
    // endpoints keep Cognito, Secrets Manager and KMS reachable from VPC Lambdas
    // without replacing the existing VPC or Aurora cluster.
    const lambdaSg = new ec2.SecurityGroup(this, "AuthLambdaSg", {
      vpc,
      description: "Chamey test auth Lambdas",
      allowAllOutbound: true,
    });
    dbSecurityGroup.addIngressRule(lambdaSg, ec2.Port.tcp(5432), "Auth Lambdas to Aurora");

    const endpointSg = new ec2.SecurityGroup(this, "VpcEndpointSg", {
      vpc,
      description: "Chamey test VPC interface endpoints",
      allowAllOutbound: true,
    });
    endpointSg.addIngressRule(lambdaSg, ec2.Port.tcp(443), "HTTPS from auth Lambdas");

    const isolatedSubnets = { subnetType: ec2.SubnetType.PRIVATE_ISOLATED };
    for (const [id, service] of [
      ["CognitoIdpEndpoint", ec2.InterfaceVpcEndpointAwsService.COGNITO_IDP],
      ["SecretsManagerEndpoint", ec2.InterfaceVpcEndpointAwsService.SECRETS_MANAGER],
      ["KmsEndpoint", ec2.InterfaceVpcEndpointAwsService.KMS],
    ] as const) {
      new ec2.InterfaceVpcEndpoint(this, id, {
        vpc,
        service,
        subnets: isolatedSubnets,
        securityGroups: [endpointSg],
        privateDnsEnabled: true,
      });
    }

    const healthLogs = new logs.LogGroup(this, "HealthLogs", {
      retention: logs.RetentionDays.ONE_MONTH,
      encryptionKey: dataKey,
      removalPolicy: cdk.RemovalPolicy.DESTROY,
    });
    healthLogs.node.addDependency(dataKey);
    const configLogs = new logs.LogGroup(this, "ConfigLogs", {
      retention: logs.RetentionDays.ONE_MONTH,
      encryptionKey: dataKey,
      removalPolicy: cdk.RemovalPolicy.DESTROY,
    });
    configLogs.node.addDependency(dataKey);

    const healthFn = new lambdaNodejs.NodejsFunction(this, "HealthFn", {
      functionName: "chamey-test-health",
      runtime: lambda.Runtime.NODEJS_22_X,
      entry: path.join(currentDir, "../../backend/src/handlers/health.ts"),
      handler: "handler",
      projectRoot: path.join(currentDir, "../.."),
      depsLockFilePath: path.join(currentDir, "../../backend/package-lock.json"),
      timeout: cdk.Duration.seconds(10),
      memorySize: 256,
      tracing: lambda.Tracing.ACTIVE,
      logGroup: healthLogs,
      bundling: { minify: true, sourceMap: true, target: "node22" },
    });

    const configFn = new lambdaNodejs.NodejsFunction(this, "ConfigFn", {
      functionName: "chamey-test-config",
      runtime: lambda.Runtime.NODEJS_22_X,
      entry: path.join(currentDir, "../../backend/src/handlers/config.ts"),
      handler: "handler",
      projectRoot: path.join(currentDir, "../.."),
      depsLockFilePath: path.join(currentDir, "../../backend/package-lock.json"),
      timeout: cdk.Duration.seconds(10),
      memorySize: 256,
      tracing: lambda.Tracing.ACTIVE,
      logGroup: configLogs,
      environment: STAGE1_LAMBDA_ENV,
      bundling: { minify: true, sourceMap: true, target: "node22" },
    });

    const authLogs = new logs.LogGroup(this, "AuthLogs", {
      retention: logs.RetentionDays.ONE_MONTH,
      encryptionKey: dataKey,
      removalPolicy: cdk.RemovalPolicy.DESTROY,
    });
    authLogs.node.addDependency(dataKey);
    const meLogs = new logs.LogGroup(this, "MeLogs", {
      retention: logs.RetentionDays.ONE_MONTH,
      encryptionKey: dataKey,
      removalPolicy: cdk.RemovalPolicy.DESTROY,
    });
    meLogs.node.addDependency(dataKey);
    const migrateLogs = new logs.LogGroup(this, "MigrateLogs", {
      retention: logs.RetentionDays.ONE_MONTH,
      encryptionKey: dataKey,
      removalPolicy: cdk.RemovalPolicy.DESTROY,
    });
    migrateLogs.node.addDependency(dataKey);

    const dbEnv = {
      AURORA_SECRET_ARN: aurora.secret?.secretArn ?? "",
      COGNITO_USER_POOL_ID: userPool.userPoolId,
      COGNITO_CLIENT_ID: userPoolClient.userPoolClientId,
      CHAMEY_RDS_CA_PATH: "/var/task/rds-global-bundle.pem",
    };

    const vpcLambdaProps = {
      runtime: lambda.Runtime.NODEJS_22_X,
      handler: "handler" as const,
      projectRoot: path.join(currentDir, "../.."),
      depsLockFilePath: path.join(currentDir, "../../backend/package-lock.json"),
      timeout: cdk.Duration.seconds(20),
      memorySize: 512,
      tracing: lambda.Tracing.ACTIVE,
      vpc,
      vpcSubnets: isolatedSubnets,
      securityGroups: [lambdaSg],
      environment: dbEnv,
      bundling: {
        minify: true,
        sourceMap: true,
        target: "node22",
        commandHooks: {
          beforeBundling(): string[] {
            return [];
          },
          beforeInstall(): string[] {
            return [];
          },
          afterBundling(_inputDir: string, outputDir: string): string[] {
            return [
              `cp ${path.join(currentDir, "../../backend/certs/rds-global-bundle.pem")} ${outputDir}/rds-global-bundle.pem`,
            ];
          },
        },
      },
    };

    const authFn = new lambdaNodejs.NodejsFunction(this, "AuthFn", {
      ...vpcLambdaProps,
      functionName: "chamey-test-auth",
      entry: path.join(currentDir, "../../backend/src/handlers/auth.ts"),
      logGroup: authLogs,
    });
    const meFn = new lambdaNodejs.NodejsFunction(this, "MeFn", {
      ...vpcLambdaProps,
      functionName: "chamey-test-me",
      entry: path.join(currentDir, "../../backend/src/handlers/me.ts"),
      logGroup: meLogs,
    });
    const migrateFn = new lambdaNodejs.NodejsFunction(this, "MigrateFn", {
      ...vpcLambdaProps,
      functionName: "chamey-test-migrate",
      entry: path.join(currentDir, "../../backend/src/handlers/migrate.ts"),
      timeout: cdk.Duration.minutes(2),
      logGroup: migrateLogs,
    });

    aurora.secret?.grantRead(authFn);
    aurora.secret?.grantRead(meFn);
    aurora.secret?.grantRead(migrateFn);
    dataKey.grantDecrypt(authFn);
    dataKey.grantDecrypt(meFn);
    dataKey.grantDecrypt(migrateFn);

    authFn.addToRolePolicy(
      new iam.PolicyStatement({
        actions: [
          "cognito-idp:SignUp",
          "cognito-idp:ConfirmSignUp",
          "cognito-idp:ResendConfirmationCode",
          "cognito-idp:InitiateAuth",
          "cognito-idp:ForgotPassword",
          "cognito-idp:ConfirmForgotPassword",
          "cognito-idp:GlobalSignOut",
          "cognito-idp:AdminUserGlobalSignOut",
          "cognito-idp:AdminDeleteUser",
        ],
        resources: [userPool.userPoolArn],
      }),
    );

    const apiLogs = new logs.LogGroup(this, "ApiAccessLogs", {
      retention: logs.RetentionDays.ONE_MONTH,
      encryptionKey: dataKey,
      removalPolicy: cdk.RemovalPolicy.DESTROY,
    });
    apiLogs.node.addDependency(dataKey);

    const api = new apigateway.RestApi(this, "Api", {
      restApiName: "chamey-test",
      description: "Chamey test API",
      deployOptions: {
        stageName: "v1",
        tracingEnabled: true,
        metricsEnabled: true,
        loggingLevel: apigateway.MethodLoggingLevel.INFO,
        accessLogDestination: new apigateway.LogGroupLogDestination(apiLogs),
        accessLogFormat: apigateway.AccessLogFormat.jsonWithStandardFields(),
        throttlingRateLimit: 50,
        throttlingBurstLimit: 100,
      },
      defaultCorsPreflightOptions: {
        allowOrigins: apigateway.Cors.ALL_ORIGINS,
        allowMethods: ["GET", "POST", "PATCH", "DELETE", "OPTIONS"],
        allowHeaders: [
          "Authorization",
          "Content-Type",
          "X-Request-Id",
          "Accept-Language",
          "X-App-Version",
          "X-Device-Id",
          "Idempotency-Key",
        ],
      },
      cloudWatchRole: true,
    });

    api.root.addResource("health").addMethod("GET", new apigateway.LambdaIntegration(healthFn));
    api.root.addResource("config").addMethod("GET", new apigateway.LambdaIntegration(configFn));

    const authorizer = new apigateway.CognitoUserPoolsAuthorizer(this, "CognitoAuthorizer", {
      cognitoUserPools: [userPool],
      authorizerName: "chamey-test-cognito",
      identitySource: "method.request.header.Authorization",
    });

    const auth = api.root.addResource("auth");
    const authIntegration = new apigateway.LambdaIntegration(authFn);
    for (const route of [
      "signup",
      "verify-email",
      "resend-verification",
      "login",
      "refresh",
      "forgot-password",
      "reset-password",
    ]) {
      auth.addResource(route).addMethod("POST", authIntegration);
    }
    auth.addResource("logout").addMethod("POST", authIntegration);
    api.root.addResource("me").addMethod("GET", new apigateway.LambdaIntegration(meFn), {
      authorizer,
      authorizationType: apigateway.AuthorizationType.COGNITO,
    });

    const migrateProvider = new cr.Provider(this, "Stage2MigrateProvider", {
      onEventHandler: migrateFn,
      logGroup: migrateLogs,
    });
    const migration = new cdk.CustomResource(this, "Stage2Schema", {
      serviceToken: migrateProvider.serviceToken,
      properties: {
        migrationId: "003_stage3_media",
        deployedAt: "stage3",
      },
    });
    migration.node.addDependency(aurora);
    migration.node.addDependency(migrateFn);

    new ssm.StringParameter(this, "ApiUrlParam", {
      parameterName: "/chamey/test/api-url",
      stringValue: api.url,
    });
    new ssm.StringParameter(this, "UserPoolIdParam", {
      parameterName: "/chamey/test/cognito-user-pool-id",
      stringValue: userPool.userPoolId,
    });
    new ssm.StringParameter(this, "UserPoolClientIdParam", {
      parameterName: "/chamey/test/cognito-user-pool-client-id",
      stringValue: userPoolClient.userPoolClientId,
    });
    new ssm.StringParameter(this, "ApplicationIdParam", {
      parameterName: "/chamey/test/application-id",
      stringValue: APPLICATION_ID,
    });

    const api5xx = new cloudwatch.Alarm(this, "Api5xxAlarm", {
      alarmName: "chamey-test-api-5xx",
      metric: api.metricServerError({ period: cdk.Duration.minutes(5) }),
      threshold: 5,
      evaluationPeriods: 1,
      treatMissingData: cloudwatch.TreatMissingData.NOT_BREACHING,
    });

    const healthErrors = new cloudwatch.Alarm(this, "HealthErrorAlarm", {
      alarmName: "chamey-test-health-errors",
      metric: healthFn.metricErrors({ period: cdk.Duration.minutes(5) }),
      threshold: 1,
      evaluationPeriods: 1,
      treatMissingData: cloudwatch.TreatMissingData.NOT_BREACHING,
    });

    new cloudwatch.Dashboard(this, "Dashboard", {
      dashboardName: "chamey-test",
      widgets: [
        [
          new cloudwatch.GraphWidget({
            title: "API latency and errors",
            left: [api.metricLatency(), api.metricServerError(), api.metricClientError()],
          }),
          new cloudwatch.GraphWidget({
            title: "Lambda health/config",
            left: [healthFn.metricInvocations(), configFn.metricInvocations()],
            right: [healthFn.metricErrors(), configFn.metricErrors()],
          }),
        ],
      ],
    });

    const media = addMediaPlane(this, {
      vpc,
      lambdaSg,
      endpointSg,
      dataKey,
      dbEnv,
      api,
      authorizer,
    });
    aurora.secret?.grantRead(media.mediaFn);
    aurora.secret?.grantRead(media.workerFn);
    dataKey.grantDecrypt(media.mediaFn);
    dataKey.grantDecrypt(media.workerFn);

    this.createBudgets();

    this.apiUrl = new cdk.CfnOutput(this, "ApiUrl", {
      value: api.url,
      description: "Temporary API Gateway URL until the public domain is confirmed",
    });
    this.userPoolId = new cdk.CfnOutput(this, "UserPoolId", {
      value: userPool.userPoolId,
    });
    new cdk.CfnOutput(this, "UserPoolClientId", {
      value: userPoolClient.userPoolClientId,
    });
    new cdk.CfnOutput(this, "AuroraClusterIdentifier", {
      value: aurora.clusterIdentifier,
    });
    new cdk.CfnOutput(this, "Region", { value: CHAMEY_REGION });
    new cdk.CfnOutput(this, "Api5xxAlarmName", { value: api5xx.alarmName });
    new cdk.CfnOutput(this, "HealthErrorAlarmName", { value: healthErrors.alarmName });
  }

  private createBudgets(): void {
    const email = budgetAlertEmail(this);
    const thresholds = budgetThresholds(this);
    const subscribers = email
      ? [{ subscriptionType: "EMAIL", address: email }]
      : undefined;

    const makeBudget = (id: string, name: string, amount: number) => {
      new budgets.CfnBudget(this, id, {
        budget: {
          budgetName: name,
          budgetType: "COST",
          timeUnit: "MONTHLY",
          budgetLimit: { amount, unit: "USD" },
        },
        notificationsWithSubscribers: subscribers
          ? [
              {
                notification: {
                  notificationType: "ACTUAL",
                  comparisonOperator: "GREATER_THAN",
                  threshold: 100,
                  thresholdType: "PERCENTAGE",
                },
                subscribers,
              },
              {
                notification: {
                  notificationType: "FORECASTED",
                  comparisonOperator: "GREATER_THAN",
                  threshold: 100,
                  thresholdType: "PERCENTAGE",
                },
                subscribers,
              },
            ]
          : undefined,
      });
    };

    makeBudget("BudgetLow", "chamey-monthly-low", thresholds.low);
    makeBudget("BudgetMid", "chamey-monthly-mid", thresholds.mid);
    makeBudget("BudgetHigh", "chamey-monthly-high", thresholds.high);
  }
}
