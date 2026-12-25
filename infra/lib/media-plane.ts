import * as path from "node:path";
import { fileURLToPath } from "node:url";
import * as cdk from "aws-cdk-lib";
import * as apigateway from "aws-cdk-lib/aws-apigateway";
import * as cloudfront from "aws-cdk-lib/aws-cloudfront";
import * as origins from "aws-cdk-lib/aws-cloudfront-origins";
import * as ec2 from "aws-cdk-lib/aws-ec2";
import * as events from "aws-cdk-lib/aws-events";
import * as targets from "aws-cdk-lib/aws-events-targets";
import * as iam from "aws-cdk-lib/aws-iam";
import * as kms from "aws-cdk-lib/aws-kms";
import * as lambda from "aws-cdk-lib/aws-lambda";
import * as lambdaNodejs from "aws-cdk-lib/aws-lambda-nodejs";
import * as logs from "aws-cdk-lib/aws-logs";
import * as s3 from "aws-cdk-lib/aws-s3";
import * as s3deploy from "aws-cdk-lib/aws-s3-deployment";
import * as sns from "aws-cdk-lib/aws-sns";
import * as snsSubscriptions from "aws-cdk-lib/aws-sns-subscriptions";
import type { Construct } from "constructs";

const currentDir = path.dirname(fileURLToPath(import.meta.url));

export type MediaPlaneProps = {
  vpc: ec2.Vpc;
  lambdaSg: ec2.SecurityGroup;
  endpointSg: ec2.SecurityGroup;
  dataKey: kms.Key;
  dbEnv: Record<string, string>;
  api: apigateway.RestApi;
  authorizer: apigateway.CognitoUserPoolsAuthorizer;
};

export function addMediaPlane(scope: Construct, props: MediaPlaneProps): {
  rawBucket: s3.Bucket;
  processedBucket: s3.Bucket;
  distribution: cloudfront.Distribution;
  mediaFn: lambdaNodejs.NodejsFunction;
  workerFn: lambdaNodejs.NodejsFunction;
} {
  const isolatedSubnets = { subnetType: ec2.SubnetType.PRIVATE_ISOLATED };

  props.vpc.addGatewayEndpoint("S3GatewayEndpoint", {
    service: ec2.GatewayVpcEndpointAwsService.S3,
    subnets: [isolatedSubnets],
  });

  const interfaceServices: Array<[string, ec2.InterfaceVpcEndpointAwsService | ec2.InterfaceVpcEndpointService]> = [
    ["MediaConvertEndpoint", new ec2.InterfaceVpcEndpointService(`com.amazonaws.${cdk.Stack.of(scope).region}.mediaconvert`, 443)],
    ["RekognitionEndpoint", ec2.InterfaceVpcEndpointAwsService.REKOGNITION],
    ["TranscribeEndpoint", new ec2.InterfaceVpcEndpointService(`com.amazonaws.${cdk.Stack.of(scope).region}.transcribe`, 443)],
    ["EventBridgeEndpoint", ec2.InterfaceVpcEndpointAwsService.EVENTBRIDGE],
    ["SnsEndpoint", ec2.InterfaceVpcEndpointAwsService.SNS],
  ];
  for (const [id, service] of interfaceServices) {
    new ec2.InterfaceVpcEndpoint(scope, id, {
      vpc: props.vpc,
      service,
      subnets: isolatedSubnets,
      securityGroups: [props.endpointSg],
      privateDnsEnabled: true,
    });
  }

  const rawBucket = new s3.Bucket(scope, "RawUploadsBucket", {
    blockPublicAccess: s3.BlockPublicAccess.BLOCK_ALL,
    encryption: s3.BucketEncryption.KMS,
    encryptionKey: props.dataKey,
    enforceSSL: true,
    versioned: false,
    cors: [
      {
        allowedMethods: [s3.HttpMethods.GET, s3.HttpMethods.PUT, s3.HttpMethods.POST, s3.HttpMethods.HEAD],
        allowedOrigins: ["*"],
        allowedHeaders: ["*"],
        exposedHeaders: ["ETag", "etag"],
        maxAge: 3000,
      },
    ],
    lifecycleRules: [
      {
        abortIncompleteMultipartUploadAfter: cdk.Duration.days(7),
      },
    ],
    removalPolicy: cdk.RemovalPolicy.DESTROY,
    autoDeleteObjects: true,
  });

  const processedBucket = new s3.Bucket(scope, "ProcessedMediaBucket", {
    blockPublicAccess: s3.BlockPublicAccess.BLOCK_ALL,
    encryption: s3.BucketEncryption.KMS,
    encryptionKey: props.dataKey,
    enforceSSL: true,
    removalPolicy: cdk.RemovalPolicy.DESTROY,
    autoDeleteObjects: true,
  });

  const distribution = new cloudfront.Distribution(scope, "MediaCdn", {
    comment: "Chamey test processed media",
    defaultBehavior: {
      origin: origins.S3BucketOrigin.withOriginAccessControl(processedBucket),
      viewerProtocolPolicy: cloudfront.ViewerProtocolPolicy.REDIRECT_TO_HTTPS,
      allowedMethods: cloudfront.AllowedMethods.ALLOW_GET_HEAD_OPTIONS,
      cachedMethods: cloudfront.CachedMethods.CACHE_GET_HEAD_OPTIONS,
      cachePolicy: cloudfront.CachePolicy.CACHING_OPTIMIZED,
      compress: true,
    },
    minimumProtocolVersion: cloudfront.SecurityPolicyProtocol.TLS_V1_2_2021,
  });

  const watermarkDeployment = new s3deploy.BucketDeployment(scope, "WatermarkDeployment", {
    sources: [s3deploy.Source.asset(path.join(currentDir, "../assets"))],
    destinationBucket: processedBucket,
    destinationKeyPrefix: "brand",
  });
  props.dataKey.grantEncryptDecrypt(watermarkDeployment.handlerRole);

  const mediaConvertRole = new iam.Role(scope, "MediaConvertRole", {
    assumedBy: new iam.ServicePrincipal("mediaconvert.amazonaws.com"),
    description: "Chamey test MediaConvert job role",
  });
  rawBucket.grantRead(mediaConvertRole);
  processedBucket.grantReadWrite(mediaConvertRole);
  props.dataKey.grantEncryptDecrypt(mediaConvertRole);

  const rekognitionRole = new iam.Role(scope, "RekognitionSnsRole", {
    assumedBy: new iam.ServicePrincipal("rekognition.amazonaws.com"),
  });
  const rekognitionTopic = new sns.Topic(scope, "RekognitionTopic", {
    displayName: "chamey-test-rekognition",
    masterKey: props.dataKey,
  });
  rekognitionTopic.grantPublish(rekognitionRole);

  processedBucket.addToResourcePolicy(
    new iam.PolicyStatement({
      principals: [new iam.ServicePrincipal("transcribe.amazonaws.com")],
      actions: ["s3:GetObject", "s3:PutObject", "s3:AbortMultipartUpload"],
      resources: [processedBucket.arnForObjects("videos/*")],
    }),
  );
  processedBucket.addToResourcePolicy(
    new iam.PolicyStatement({
      principals: [new iam.ServicePrincipal("transcribe.amazonaws.com")],
      actions: ["s3:ListBucket", "s3:GetBucketLocation"],
      resources: [processedBucket.bucketArn],
    }),
  );

  const mediaLogs = new logs.LogGroup(scope, "MediaLogs", {
    retention: logs.RetentionDays.ONE_MONTH,
    encryptionKey: props.dataKey,
    removalPolicy: cdk.RemovalPolicy.DESTROY,
  });
  mediaLogs.node.addDependency(props.dataKey);
  const workerLogs = new logs.LogGroup(scope, "MediaWorkerLogs", {
    retention: logs.RetentionDays.ONE_MONTH,
    encryptionKey: props.dataKey,
    removalPolicy: cdk.RemovalPolicy.DESTROY,
  });
  workerLogs.node.addDependency(props.dataKey);

  const mediaEnv = {
    ...props.dbEnv,
    CHAMEY_RAW_BUCKET: rawBucket.bucketName,
    CHAMEY_PROCESSED_BUCKET: processedBucket.bucketName,
    CHAMEY_CLOUDFRONT_URL: `https://${distribution.distributionDomainName}`,
    CHAMEY_MEDIACONVERT_ROLE_ARN: mediaConvertRole.roleArn,
    CHAMEY_REKOGNITION_TOPIC_ARN: rekognitionTopic.topicArn,
    CHAMEY_REKOGNITION_ROLE_ARN: rekognitionRole.roleArn,
    CHAMEY_DATA_KEY_ARN: props.dataKey.keyArn,
  };

  const bundling = {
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
  };

  const mediaFn = new lambdaNodejs.NodejsFunction(scope, "MediaFn", {
    functionName: "chamey-test-media",
    runtime: lambda.Runtime.NODEJS_22_X,
    entry: path.join(currentDir, "../../backend/src/handlers/media.ts"),
    handler: "handler",
    projectRoot: path.join(currentDir, "../.."),
    depsLockFilePath: path.join(currentDir, "../../backend/package-lock.json"),
    timeout: cdk.Duration.seconds(30),
    memorySize: 1024,
    tracing: lambda.Tracing.ACTIVE,
    vpc: props.vpc,
    vpcSubnets: isolatedSubnets,
    securityGroups: [props.lambdaSg],
    environment: mediaEnv,
    logGroup: mediaLogs,
    bundling,
  });

  const workerFn = new lambdaNodejs.NodejsFunction(scope, "MediaWorkerFn", {
    functionName: "chamey-test-media-worker",
    runtime: lambda.Runtime.NODEJS_22_X,
    entry: path.join(currentDir, "../../backend/src/handlers/media-worker.ts"),
    handler: "handler",
    projectRoot: path.join(currentDir, "../.."),
    depsLockFilePath: path.join(currentDir, "../../backend/package-lock.json"),
    timeout: cdk.Duration.minutes(5),
    memorySize: 1024,
    tracing: lambda.Tracing.ACTIVE,
    vpc: props.vpc,
    vpcSubnets: isolatedSubnets,
    securityGroups: [props.lambdaSg],
    environment: mediaEnv,
    logGroup: workerLogs,
    bundling,
  });

  for (const fn of [mediaFn, workerFn]) {
    rawBucket.grantReadWrite(fn);
    processedBucket.grantReadWrite(fn);
    props.dataKey.grantEncryptDecrypt(fn);
    fn.addToRolePolicy(
      new iam.PolicyStatement({
        actions: [
          "mediaconvert:CreateJob",
          "mediaconvert:GetJob",
          "mediaconvert:DescribeEndpoints",
          "rekognition:StartContentModeration",
          "rekognition:GetContentModeration",
          "transcribe:StartTranscriptionJob",
          "transcribe:GetTranscriptionJob",
        ],
        resources: ["*"],
      }),
    );
    fn.addToRolePolicy(
      new iam.PolicyStatement({
        actions: ["iam:PassRole"],
        resources: [mediaConvertRole.roleArn, rekognitionRole.roleArn],
      }),
    );
  }

  rekognitionTopic.addSubscription(new snsSubscriptions.LambdaSubscription(workerFn));

  new events.Rule(scope, "MediaConvertRule", {
    eventPattern: {
      source: ["aws.mediaconvert"],
      detailType: ["MediaConvert Job State Change"],
    },
    targets: [new targets.LambdaFunction(workerFn)],
  });
  new events.Rule(scope, "TranscribeRule", {
    eventPattern: {
      source: ["aws.transcribe"],
      detailType: ["Transcribe Job State Change"],
    },
    targets: [new targets.LambdaFunction(workerFn)],
  });

  const integration = new apigateway.LambdaIntegration(mediaFn);
  const auth = {
    authorizer: props.authorizer,
    authorizationType: apigateway.AuthorizationType.COGNITO,
  };

  const uploads = props.api.root.addResource("uploads");
  uploads.addResource("init").addMethod("POST", integration, auth);
  uploads.addMethod("POST", integration, auth);
  const uploadId = uploads.addResource("{uploadId}");
  uploadId.addMethod("GET", integration, auth);
  uploadId.addResource("parts").addMethod("GET", integration, auth);
  uploadId.getResource("parts")?.addMethod("POST", integration, auth);
  uploadId.addResource("complete").addMethod("POST", integration, auth);
  uploadId.addResource("abort").addMethod("POST", integration, auth);

  const videos = props.api.root.addResource("videos");
  const videoId = videos.addResource("{videoId}");
  videoId.addMethod("GET", integration, auth);
  videoId.addResource("captions").addMethod("PATCH", integration, auth);
  videoId.getResource("captions")?.addMethod("POST", integration, auth);
  videoId.addResource("download").addMethod("GET", integration, auth);
  videoId.getResource("download")?.addMethod("POST", integration, auth);

  const sounds = props.api.root.addResource("sounds");
  const soundId = sounds.addResource("{soundId}");
  soundId.addMethod("GET", integration, auth);
  soundId.addResource("videos").addMethod("GET", integration, auth);
  const favorite = soundId.addResource("favorite");
  favorite.addMethod("POST", integration, auth);
  favorite.addMethod("DELETE", integration, auth);

  const me = props.api.root.getResource("me") ?? props.api.root.addResource("me");
  me.addResource("videos").addMethod("GET", integration, auth);
  const meSounds = me.addResource("sounds");
  meSounds.addResource("favorites").addMethod("GET", integration, auth);

  new cdk.CfnOutput(scope, "MediaCdnUrl", {
    value: `https://${distribution.distributionDomainName}`,
  });
  new cdk.CfnOutput(scope, "RawUploadsBucketName", { value: rawBucket.bucketName });
  new cdk.CfnOutput(scope, "ProcessedMediaBucketName", { value: processedBucket.bucketName });

  return { rawBucket, processedBucket, distribution, mediaFn, workerFn };
}
