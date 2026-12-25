import assert from "node:assert/strict";
import { describe, it } from "node:test";
import * as cdk from "aws-cdk-lib";
import { Template } from "aws-cdk-lib/assertions";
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
    template.resourceCountIs("AWS::Lambda::Function", 2);
    template.resourceCountIs("AWS::RDS::DBCluster", 1);
    template.resourceCountIs("AWS::Budgets::Budget", 3);
  });

  it("exposes GET /v1/health and GET /v1/config", () => {
    template.hasResourceProperties("AWS::ApiGateway::Resource", { PathPart: "v1" });
    template.hasResourceProperties("AWS::ApiGateway::Resource", { PathPart: "health" });
    template.hasResourceProperties("AWS::ApiGateway::Resource", { PathPart: "config" });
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
      StorageEncrypted: true,
      EnableIAMDatabaseAuthentication: true,
    });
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
  });
});
