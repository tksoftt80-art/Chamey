import type { APIGatewayProxyEvent, APIGatewayProxyResult } from "aws-lambda";
import { createCognitoPort } from "../auth/cognito.js";
import { createPgStore } from "../auth/store.js";
import {
  AuthFailure,
  forgotPassword,
  login,
  logout,
  refresh,
  resendVerification,
  resetPassword,
  signup,
  verifyEmail,
  type AuthRuntime,
} from "../auth/service.js";
import { cognitoErrorName } from "../auth/cognito.js";
import { authFailure, authSuccess } from "../http/auth-response.js";
import { localeFrom, requestIdFrom } from "../http/envelope.js";

let runtime: AuthRuntime | undefined;

function getRuntime(): AuthRuntime {
  if (!runtime) {
    runtime = { cognito: createCognitoPort(), store: createPgStore() };
  }
  return runtime;
}

function routeKey(event: APIGatewayProxyEvent): string {
  const path = event.path.replace(/\/+$/, "");
  return `${event.httpMethod.toUpperCase()} ${path}`;
}

export async function handler(event: APIGatewayProxyEvent): Promise<APIGatewayProxyResult> {
  const requestId = requestIdFrom(event);
  const locale = localeFrom(event);
  const key = routeKey(event);

  try {
    const current = getRuntime();
    switch (key) {
      case "POST /v1/auth/signup":
      case "POST /auth/signup":
        return authSuccess(await signup(current, event), requestId, 201);
      case "POST /v1/auth/verify-email":
      case "POST /auth/verify-email":
        return authSuccess(await verifyEmail(current, event), requestId);
      case "POST /v1/auth/resend-verification":
      case "POST /auth/resend-verification":
        return authSuccess(await resendVerification(current, event), requestId);
      case "POST /v1/auth/login":
      case "POST /auth/login":
        return authSuccess(await login(current, event), requestId);
      case "POST /v1/auth/refresh":
      case "POST /auth/refresh":
        return authSuccess(await refresh(current, event), requestId);
      case "POST /v1/auth/logout":
      case "POST /auth/logout":
        return authSuccess(await logout(current, event), requestId);
      case "POST /v1/auth/forgot-password":
      case "POST /auth/forgot-password":
        return authSuccess(await forgotPassword(current, event), requestId);
      case "POST /v1/auth/reset-password":
      case "POST /auth/reset-password":
        return authSuccess(await resetPassword(current, event), requestId);
      default:
        return {
          statusCode: 404,
          headers: {
            "content-type": "application/json; charset=utf-8",
            "x-request-id": requestId,
            "cache-control": "no-store",
          },
          body: JSON.stringify({
            error: {
              code: "NOT_FOUND",
              message: locale === "ro" ? "Resursa cerută nu a fost găsită." : "The requested resource was not found.",
              details: [],
              requestId,
            },
          }),
        };
    }
  } catch (error) {
    const failure = error instanceof AuthFailure ? error : null;
    console.error("auth_handler_failed", {
      requestId,
      route: key,
      reason: error instanceof Error ? error.name : "unknown",
      code: failure?.code ?? "INTERNAL",
      details: (failure?.details ?? []).map((item) => ({ field: item.field, issue: item.issue })),
      cognitoErrorName: failure?.cognitoErrorName ?? (error instanceof Error ? cognitoErrorName(error) : "unknown"),
    });
    return authFailure(error, requestId, locale);
  }
}
