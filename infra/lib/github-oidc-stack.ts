import * as cdk from "aws-cdk-lib";
import * as iam from "aws-cdk-lib/aws-iam";
import type { Construct } from "constructs";
import { GITHUB_OWNER, GITHUB_REPO } from "./stage1-config.js";

/**
 * One-time bootstrap stack. Deploy with the account owner's IAM Identity Center
 * session, never with long-lived access keys in CI.
 */
export class GithubOidcStack extends cdk.Stack {
  constructor(scope: Construct, id: string, props?: cdk.StackProps) {
    super(scope, id, props);

    const provider = new iam.OpenIdConnectProvider(this, "GithubOidc", {
      url: "https://token.actions.githubusercontent.com",
      clientIds: ["sts.amazonaws.com"],
    });

    const role = new iam.Role(this, "GithubTestDeployRole", {
      roleName: "chamey-github-test-deploy",
      assumedBy: new iam.WebIdentityPrincipal(provider.openIdConnectProviderArn, {
        StringEquals: {
          "token.actions.githubusercontent.com:aud": "sts.amazonaws.com",
        },
        StringLike: {
          "token.actions.githubusercontent.com:sub": [
            `repo:${GITHUB_OWNER}/${GITHUB_REPO}:ref:refs/heads/main`,
            `repo:${GITHUB_OWNER}/${GITHUB_REPO}:ref:refs/heads/cursor/chamey-etapa-1-foundation-6c88`,
            `repo:${GITHUB_OWNER}/${GITHUB_REPO}:environment:test`,
            `repo:${GITHUB_OWNER}/${GITHUB_REPO}:pull_request`,
          ],
        },
      }),
      description: "GitHub Actions OIDC role for Chamey AWS test deploys",
      maxSessionDuration: cdk.Duration.hours(1),
    });

    role.addToPolicy(
      new iam.PolicyStatement({
        sid: "CdkDeploy",
        actions: [
          "cloudformation:*",
          "ssm:GetParameter",
          "ssm:GetParameters",
          "ssm:PutParameter",
          "ssm:DeleteParameter",
          "iam:PassRole",
          "iam:GetRole",
          "iam:CreateRole",
          "iam:DeleteRole",
          "iam:AttachRolePolicy",
          "iam:DetachRolePolicy",
          "iam:PutRolePolicy",
          "iam:DeleteRolePolicy",
          "iam:GetRolePolicy",
          "iam:TagRole",
          "iam:UntagRole",
          "sts:AssumeRole",
          "s3:*",
          "ec2:*",
          "rds:*",
          "kms:*",
          "cognito-idp:*",
          "lambda:*",
          "apigateway:*",
          "logs:*",
          "cloudwatch:*",
          "budgets:*",
          "secretsmanager:*",
          "xray:*",
          "events:*",
        ],
        resources: ["*"],
      }),
    );

    new cdk.CfnOutput(this, "GithubTestRoleArn", {
      value: role.roleArn,
      description: "Store this value as the GitHub Actions secret AWS_TEST_ROLE_ARN",
    });
  }
}
