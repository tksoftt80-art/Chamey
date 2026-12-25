export const CHAMEY_REGION = "eu-central-1";
export const APPLICATION_ID = "app.chamey.android";
export const GITHUB_OWNER = "tksoftt80-art";
export const GITHUB_REPO = "Chamey";
export const GITHUB_OWNER_ID = "373333432";
export const GITHUB_REPO_ID = "1510754084";

export const STAGE1_LAMBDA_ENV: Record<string, string> = {
  CHAMEY_MIN_APP_VERSION: "0.1.0",
  CHAMEY_LOCALES: "en,ro",
  CHAMEY_UPLOAD_IN_APP_MAX_DURATION_MS: "480000",
  CHAMEY_UPLOAD_IMPORT_MAX_DURATION_MS: "3600000",
  CHAMEY_UPLOAD_IMPORT_MAX_BYTES: "8589934592",
  CHAMEY_UPLOAD_MULTIPART_THRESHOLD_BYTES: "16777216",
  CHAMEY_GIFT_CONFIRMATION_THRESHOLD_COINS: "100",
  CHAMEY_FEATURE_ACCOUNTS: "true",
  CHAMEY_FEATURE_FEED: "false",
  CHAMEY_FEATURE_UPLOAD: "false",
  CHAMEY_FEATURE_LIVE: "false",
  CHAMEY_FEATURE_WALLET: "false",
  CHAMEY_FEATURE_MAINTENANCE: "false",
  CHAMEY_TERMS_VERSION: "2026-12-01",
  CHAMEY_PRIVACY_VERSION: "2026-12-01",
  CHAMEY_MIN_APP_AGE: "16",
  CHAMEY_PASSWORD_MIN_LENGTH: "10",
};

export function budgetThresholds(scope: { node: { tryGetContext: (key: string) => unknown } }): {
  low: number;
  mid: number;
  high: number;
} {
  const low = Number(scope.node.tryGetContext("budgetLowUsd") ?? process.env.AWS_BUDGET_LOW_USD ?? 100);
  const mid = Number(scope.node.tryGetContext("budgetMidUsd") ?? process.env.AWS_BUDGET_MID_USD ?? 300);
  const high = Number(scope.node.tryGetContext("budgetHighUsd") ?? process.env.AWS_BUDGET_HIGH_USD ?? 500);
  return { low, mid, high };
}

export function budgetAlertEmail(scope: {
  node: { tryGetContext: (key: string) => unknown };
}): string | undefined {
  const fromContext = scope.node.tryGetContext("budgetAlertEmail");
  if (typeof fromContext === "string" && fromContext.includes("@")) {
    return fromContext;
  }
  const fromEnv = process.env.AWS_BUDGET_ALERT_EMAIL;
  if (fromEnv && fromEnv.includes("@")) {
    return fromEnv;
  }
  return undefined;
}
