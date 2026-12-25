import { randomUUID } from "node:crypto";
import type { APIGatewayProxyEvent, APIGatewayProxyResult } from "aws-lambda";
import { headerValue, resolveLocale, type Locale } from "./locale.js";

export type ErrorCode =
  | "VALIDATION_ERROR"
  | "UNAUTHENTICATED"
  | "FORBIDDEN"
  | "NOT_FOUND"
  | "CONFLICT"
  | "BUSINESS_RULE"
  | "RATE_LIMITED"
  | "INTERNAL"
  | "UNAVAILABLE";

const STATUS_BY_CODE: Record<ErrorCode, number> = {
  VALIDATION_ERROR: 400,
  UNAUTHENTICATED: 401,
  FORBIDDEN: 403,
  NOT_FOUND: 404,
  CONFLICT: 409,
  BUSINESS_RULE: 422,
  RATE_LIMITED: 429,
  INTERNAL: 500,
  UNAVAILABLE: 503,
};

const MESSAGES: Record<Locale, Record<ErrorCode, string>> = {
  en: {
    VALIDATION_ERROR: "The request is invalid.",
    UNAUTHENTICATED: "Authentication is required.",
    FORBIDDEN: "You do not have access to this resource.",
    NOT_FOUND: "The requested resource was not found.",
    CONFLICT: "The request conflicts with the current state.",
    BUSINESS_RULE: "This action is not allowed.",
    RATE_LIMITED: "Too many requests. Try again later.",
    INTERNAL: "Something went wrong. Try again.",
    UNAVAILABLE: "The service is temporarily unavailable.",
  },
  ro: {
    VALIDATION_ERROR: "Cererea nu este validă.",
    UNAUTHENTICATED: "Este necesară autentificarea.",
    FORBIDDEN: "Nu ai acces la această resursă.",
    NOT_FOUND: "Resursa cerută nu a fost găsită.",
    CONFLICT: "Cererea este în conflict cu starea curentă.",
    BUSINESS_RULE: "Această acțiune nu este permisă.",
    RATE_LIMITED: "Prea multe cereri. Încearcă din nou mai târziu.",
    INTERNAL: "A apărut o problemă. Încearcă din nou.",
    UNAVAILABLE: "Serviciul este temporar indisponibil.",
  },
};

export function requestIdFrom(event: APIGatewayProxyEvent): string {
  return headerValue(event.headers, "X-Request-Id") ?? randomUUID();
}

export function localeFrom(event: APIGatewayProxyEvent): Locale {
  return resolveLocale(headerValue(event.headers, "Accept-Language"));
}

export function success(
  data: unknown,
  requestId: string,
  statusCode = 200,
): APIGatewayProxyResult {
  return {
    statusCode,
    headers: jsonHeaders(requestId),
    body: JSON.stringify({
      data,
      meta: { requestId },
    }),
  };
}

export function failure(
  code: ErrorCode,
  requestId: string,
  locale: Locale,
  details: Array<Record<string, string>> = [],
): APIGatewayProxyResult {
  return {
    statusCode: STATUS_BY_CODE[code],
    headers: jsonHeaders(requestId),
    body: JSON.stringify({
      error: {
        code,
        message: MESSAGES[locale][code],
        details,
        requestId,
      },
    }),
  };
}

function jsonHeaders(requestId: string): Record<string, string> {
  return {
    "content-type": "application/json; charset=utf-8",
    "x-request-id": requestId,
    "cache-control": "no-store",
  };
}
