import type { APIGatewayProxyEvent } from "aws-lambda";

export function apiEvent(
  path: string,
  headers: Record<string, string> = {},
): APIGatewayProxyEvent {
  return {
    body: null,
    headers,
    multiValueHeaders: {},
    httpMethod: "GET",
    isBase64Encoded: false,
    path,
    pathParameters: null,
    queryStringParameters: null,
    multiValueQueryStringParameters: null,
    stageVariables: null,
    resource: path,
    requestContext: {
      accountId: "test",
      apiId: "test",
      authorizer: undefined,
      protocol: "HTTP/1.1",
      httpMethod: "GET",
      identity: {
        accessKey: null,
        accountId: null,
        apiKey: null,
        apiKeyId: null,
        caller: null,
        clientCert: null,
        cognitoAuthenticationProvider: null,
        cognitoAuthenticationType: null,
        cognitoIdentityId: null,
        cognitoIdentityPoolId: null,
        principalOrgId: null,
        sourceIp: "127.0.0.1",
        user: null,
        userAgent: "chamey-test",
        userArn: null,
      },
      path,
      stage: "test",
      requestId: "gateway-request",
      requestTimeEpoch: Date.now(),
      resourceId: "test",
      resourcePath: path,
    },
  };
}

export const STAGE1_ENV: Record<string, string> = {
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

export function apiEventWithBody(
  path: string,
  body: unknown,
  headers: Record<string, string> = {},
  method = "POST",
): APIGatewayProxyEvent {
  return {
    ...apiEvent(path, headers),
    httpMethod: method,
    body: JSON.stringify(body),
    requestContext: {
      ...apiEvent(path, headers).requestContext,
      httpMethod: method,
    },
  };
}
