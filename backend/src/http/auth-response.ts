import type { APIGatewayProxyResult } from "aws-lambda";
import type { Locale } from "./locale.js";
import { AUTH_STATUS_BY_CODE, type AuthErrorCode } from "./errors.js";
import { AuthFailure, authFailureMessage } from "../auth/service.js";

const FALLBACK: Record<Locale, Record<AuthErrorCode, string>> = {
  en: {
    VALIDATION_ERROR: "The request is invalid.",
    UNAUTHENTICATED: "Authentication is required.",
    FORBIDDEN: "You do not have access to this resource.",
    EMAIL_NOT_VERIFIED: "Verify your email before signing in.",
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
    EMAIL_NOT_VERIFIED: "Verifică emailul înainte de autentificare.",
    NOT_FOUND: "Resursa cerută nu a fost găsită.",
    CONFLICT: "Cererea este în conflict cu starea curentă.",
    BUSINESS_RULE: "Această acțiune nu este permisă.",
    RATE_LIMITED: "Prea multe cereri. Încearcă din nou mai târziu.",
    INTERNAL: "A apărut o problemă. Încearcă din nou.",
    UNAVAILABLE: "Serviciul este temporar indisponibil.",
  },
};

export function authSuccess(data: unknown, requestId: string, statusCode = 200): APIGatewayProxyResult {
  return {
    statusCode,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "x-request-id": requestId,
      "cache-control": "no-store",
    },
    body: JSON.stringify({ data, meta: { requestId } }),
  };
}

export function authFailure(error: unknown, requestId: string, locale: Locale): APIGatewayProxyResult {
  const failure = error instanceof AuthFailure ? error : new AuthFailure("INTERNAL");
  const fallback = FALLBACK[locale][failure.code];
  return {
    statusCode: AUTH_STATUS_BY_CODE[failure.code],
    headers: {
      "content-type": "application/json; charset=utf-8",
      "x-request-id": requestId,
      "cache-control": "no-store",
    },
    body: JSON.stringify({
      error: {
        code: failure.code,
        message: authFailureMessage(locale, failure, fallback),
        details: failure.details,
        requestId,
      },
    }),
  };
}
