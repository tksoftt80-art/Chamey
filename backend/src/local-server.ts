import { createServer } from "node:http";
import { randomUUID } from "node:crypto";
import type { APIGatewayProxyEvent, APIGatewayProxyResult } from "aws-lambda";
import { handler as configHandler } from "./handlers/config.js";
import { handler as healthHandler } from "./handlers/health.js";
import { failure } from "./http/envelope.js";
import { resolveLocale } from "./http/locale.js";

const port = Number.parseInt(process.env.PORT ?? "8080", 10);

function toEvent(
  method: string,
  path: string,
  headers: Record<string, string | undefined>,
): APIGatewayProxyEvent {
  return {
    body: null,
    headers,
    multiValueHeaders: {},
    httpMethod: method,
    isBase64Encoded: false,
    path,
    pathParameters: null,
    queryStringParameters: null,
    multiValueQueryStringParameters: null,
    stageVariables: null,
    resource: path,
    requestContext: {
      accountId: "local",
      apiId: "local",
      authorizer: undefined,
      protocol: "HTTP/1.1",
      httpMethod: method,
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
        userAgent: headers["user-agent"] ?? null,
        userArn: null,
      },
      path,
      stage: "local",
      requestId: headers["x-request-id"] ?? randomUUID(),
      requestTimeEpoch: Date.now(),
      resourceId: "local",
      resourcePath: path,
    },
  };
}

const server = createServer(async (req, res) => {
  const method = req.method ?? "GET";
  const url = new URL(req.url ?? "/", `http://127.0.0.1:${port}`);
  const headers: Record<string, string | undefined> = {};
  for (const [key, value] of Object.entries(req.headers)) {
    headers[key] = Array.isArray(value) ? value[0] : value;
  }

  const event = toEvent(method, url.pathname, headers);
  let result: APIGatewayProxyResult;

  if (method === "GET" && url.pathname === "/v1/health") {
    result = await healthHandler(event);
  } else if (method === "GET" && url.pathname === "/v1/config") {
    result = await configHandler(event);
  } else {
    const requestId = headers["x-request-id"] ?? randomUUID();
    result = failure("NOT_FOUND", requestId, resolveLocale(headers["accept-language"]));
  }

  res.writeHead(result.statusCode, result.headers as Record<string, string>);
  res.end(result.body);
});

server.listen(port, "127.0.0.1", () => {
  console.log(`Chamey local API listening on http://127.0.0.1:${port}`);
});
