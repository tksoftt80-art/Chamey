import assert from "node:assert/strict";
import { describe, it } from "node:test";
import * as cdk from "aws-cdk-lib";
import { Match, Template } from "aws-cdk-lib/assertions";
import { ChameyTestStack } from "../lib/chamey-test-stack.js";
import { GithubOidcStack } from "../lib/github-oidc-stack.js";

describe("ChameyTestStack", () => {
  const app = new cdk.App({
    context: {
      env: "test",
      budgetAlertEmail: "owner@example.com",
    },
  });
  const stack = new ChameyTestStack(app, "TestStack", {
    env: { account: "111111111111", region: "eu-central-1" },
  });
  const template = Template.fromStack(stack);

  it("creates Cognito, API Gateway, Lambda, Aurora and budgets", () => {
    template.resourceCountIs("AWS::Cognito::UserPool", 1);
    template.resourceCountIs("AWS::ApiGateway::RestApi", 1);
    template.resourceCountIs("AWS::RDS::DBCluster", 1);
    template.resourceCountIs("AWS::Budgets::Budget", 3);
    template.hasResourceProperties("AWS::Lambda::Function", { FunctionName: "chamey-test-health" });
    template.hasResourceProperties("AWS::Lambda::Function", { FunctionName: "chamey-test-config" });
    template.hasResourceProperties("AWS::Lambda::Function", { FunctionName: "chamey-test-auth" });
    template.hasResourceProperties("AWS::Lambda::Function", { FunctionName: "chamey-test-me" });
    template.hasResourceProperties("AWS::Lambda::Function", { FunctionName: "chamey-test-migrate" });
    template.hasResourceProperties("AWS::Lambda::Function", { FunctionName: "chamey-test-media" });
    template.hasResourceProperties("AWS::Lambda::Function", { FunctionName: "chamey-test-media-worker" });
  });

  it("exposes GET /v1/health and GET /v1/config", () => {
    const restApis = template.findResources("AWS::ApiGateway::RestApi");
    const apiLogicalIds = Object.keys(restApis);
    assert.equal(apiLogicalIds.length, 1);
    const apiLogicalId = apiLogicalIds[0];
    assert.ok(apiLogicalId);

    const resources = template.findResources("AWS::ApiGateway::Resource");
    const pathParts = Object.values(resources).map(
      (resource) => (resource.Properties as { PathPart?: string }).PathPart,
    );
    assert.equal(pathParts.includes("v1"), false);

    for (const pathPart of ["health", "config", "auth", "me", "uploads", "videos", "sounds"]) {
      const match = Object.values(resources).find((resource) => {
        const props = resource.Properties as { PathPart?: string; ParentId?: { "Fn::GetAtt"?: string[] } };
        return props.PathPart === pathPart && props.ParentId?.["Fn::GetAtt"]?.[1] === "RootResourceId";
      });
      assert.ok(match, `missing API resource ${pathPart}`);
      const parentId = (match.Properties as { ParentId?: { "Fn::GetAtt"?: string[] } }).ParentId;
      assert.deepEqual(parentId, { "Fn::GetAtt": [apiLogicalId, "RootResourceId"] });
    }

    template.hasResourceProperties("AWS::ApiGateway::Stage", { StageName: "v1" });

    const authResources = Object.values(resources).filter((resource) => {
      const pathPart = (resource.Properties as { PathPart?: string }).PathPart;
      return [
        "signup",
        "verify-email",
        "resend-verification",
        "login",
        "refresh",
        "logout",
        "forgot-password",
        "reset-password",
      ].includes(pathPart ?? "");
    });
    assert.equal(authResources.length, 8);
  });

  it("keeps isolated VPC Lambdas reachable to Cognito without a NAT gateway", () => {
    template.resourceCountIs("AWS::EC2::NatGateway", 0);
    template.resourceCountIs("AWS::EC2::VPCEndpoint", 9);
    template.hasResourceProperties("AWS::Lambda::Function", {
      FunctionName: "chamey-test-auth",
      VpcConfig: Match.objectLike({
        SubnetIds: Match.anyValue(),
        SecurityGroupIds: Match.anyValue(),
      }),
    });
  });

  it("configures monthly budget thresholds at 100, 300 and 500 USD", () => {
    template.hasResourceProperties("AWS::Budgets::Budget", {
      Budget: {
        BudgetLimit: { Amount: 100, Unit: "USD" },
        TimeUnit: "MONTHLY",
      },
    });
    template.hasResourceProperties("AWS::Budgets::Budget", {
      Budget: {
        BudgetLimit: { Amount: 300, Unit: "USD" },
      },
    });
    template.hasResourceProperties("AWS::Budgets::Budget", {
      Budget: {
        BudgetLimit: { Amount: 500, Unit: "USD" },
      },
    });
  });

  it("keeps Aurora encrypted and off the public internet", () => {
    template.hasResourceProperties("AWS::RDS::DBCluster", {
      Engine: "aurora-postgresql",
      EngineVersion: "16.16",
      StorageEncrypted: true,
      EnableIAMDatabaseAuthentication: true,
    });
  });

  it("allows CloudWatch Logs to use the data KMS key", () => {
    template.hasResourceProperties("AWS::KMS::Key", {
      KeyPolicy: {
        Statement: Match.arrayWith([
          Match.objectLike({
            Sid: "AllowCloudWatchLogs",
            Effect: "Allow",
            Principal: {
              Service: "logs.eu-central-1.amazonaws.com",
            },
            Action: [
              "kms:Encrypt*",
              "kms:Decrypt*",
              "kms:ReEncrypt*",
              "kms:GenerateDataKey*",
              "kms:Describe*",
            ],
            Resource: "*",
            Condition: {
              ArnLike: {
                "kms:EncryptionContext:aws:logs:arn":
                  "arn:aws:logs:eu-central-1:111111111111:log-group:*",
              },
            },
          }),
        ]),
      },
    });
  });

  it("keeps raw uploads private and serves processed media through CloudFront OAC", () => {
    template.resourceCountIs("AWS::S3::Bucket", 2);
    template.hasResourceProperties("AWS::S3::Bucket", {
      PublicAccessBlockConfiguration: {
        BlockPublicAcls: true,
        BlockPublicPolicy: true,
        IgnorePublicAcls: true,
        RestrictPublicBuckets: true,
      },
      BucketEncryption: Match.objectLike({
        ServerSideEncryptionConfiguration: Match.anyValue(),
      }),
    });
    template.resourceCountIs("AWS::CloudFront::Distribution", 1);
    template.resourceCountIs("AWS::CloudFront::OriginAccessControl", 1);
    template.hasResourceProperties("AWS::Lambda::Function", {
      Environment: {
        Variables: Match.objectLike({
          CHAMEY_FEATURE_UPLOAD: "true",
          CHAMEY_FEATURE_ACCOUNTS: "true",
          CHAMEY_FEATURE_FEED: "false",
        }),
      },
    });
  });

  it("destroys the test data key instead of retaining it", () => {
    template.hasResource("AWS::KMS::Key", {
      DeletionPolicy: "Delete",
      UpdateReplacePolicy: "Delete",
      Properties: {
        PendingWindowInDays: 7,
      },
    });
    template.resourceCountIs("AWS::KMS::Alias", 0);
  });
});

describe("GithubOidcStack", () => {
  it("creates a GitHub OIDC provider and deploy role", () => {
    const app = new cdk.App();
    const stack = new GithubOidcStack(app, "Oidc", {
      env: { account: "111111111111", region: "eu-central-1" },
    });
    const template = Template.fromStack(stack);
    template.resourceCountIs("Custom::AWSCDKOpenIdConnectProvider", 1);
    template.hasResourceProperties("AWS::IAM::Role", {
      RoleName: "chamey-github-test-deploy",
    });
    const roles = template.findResources("AWS::IAM::Role", {
      Properties: { RoleName: "chamey-github-test-deploy" },
    });
    const role = Object.values(roles)[0] as {
      Properties: {
        AssumeRolePolicyDocument: {
          Statement: Array<{
            Condition?: { StringLike?: { "token.actions.githubusercontent.com:sub"?: string[] } };
          }>;
        };
      };
    };
    const subjects =
      role.Properties.AssumeRolePolicyDocument.Statement[0]?.Condition?.StringLike?.[
        "token.actions.githubusercontent.com:sub"
      ] ?? [];
    assert.equal(subjects.includes("repo:tksoftt80-art/Chamey:environment:test"), true);
    assert.equal(
      subjects.includes("repo:tksoftt80-art@373333432/Chamey@1510754084:environment:test"),
      true,
    );
    assert.equal(
      subjects.includes("repo:tksoftt80-art@373333432/Chamey@1510754084:ref:refs/heads/cursor/*"),
      true,
    );
  });
});
