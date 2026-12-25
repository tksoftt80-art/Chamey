import type { APIGatewayProxyEvent, APIGatewayProxyResult } from "aws-lambda";
import { createCognitoPort } from "../auth/cognito.js";
import { createPgStore } from "../auth/store.js";
import { me, type AuthRuntime } from "../auth/service.js";
import { authFailure, authSuccess } from "../http/auth-response.js";
import { localeFrom, requestIdFrom } from "../http/envelope.js";

let runtime: AuthRuntime | undefined;

function getRuntime(): AuthRuntime {
  if (!runtime) {
    runtime = { cognito: createCognitoPort(), store: createPgStore() };
  }
  return runtime;
}

export async function handler(event: APIGatewayProxyEvent): Promise<APIGatewayProxyResult> {
  const requestId = requestIdFrom(event);
  const locale = localeFrom(event);
  try {
    return authSuccess(await me(getRuntime(), event), requestId);
  } catch (error) {
    console.error("me_handler_failed", {
      requestId,
      reason: error instanceof Error ? error.name : "unknown",
    });
    return authFailure(error, requestId, locale);
  }
}
