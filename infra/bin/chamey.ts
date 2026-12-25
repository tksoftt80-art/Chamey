#!/usr/bin/env node
import * as cdk from "aws-cdk-lib";
import { ChameyTestStack } from "../lib/chamey-test-stack.js";
import { GithubOidcStack } from "../lib/github-oidc-stack.js";
import { CHAMEY_REGION } from "../lib/stage1-config.js";

const app = new cdk.App();
const envName = String(app.node.tryGetContext("env") ?? "test");

if (envName !== "test") {
  throw new Error(`Etapa 1 supports only the test environment, received: ${envName}`);
}

const account = process.env.CDK_DEFAULT_ACCOUNT;
const region = process.env.CDK_DEFAULT_REGION ?? CHAMEY_REGION;

new ChameyTestStack(app, "ChameyTestStack", {
  env: {
    ...(account ? { account } : {}),
    region,
  },
  description: "Chamey Stage 1 foundation for the AWS test environment",
});

new GithubOidcStack(app, "ChameyGithubOidcStack", {
  env: {
    ...(account ? { account } : {}),
    region,
  },
  description: "GitHub OIDC bootstrap for Chamey test deploys",
});
