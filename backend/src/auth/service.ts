import type { APIGatewayProxyEvent } from "aws-lambda";
import { headerValue, type Locale } from "../http/locale.js";
import { localizedAuthMessage } from "../http/errors.js";
import { evaluateAge } from "./age.js";
import { cognitoErrorMessage, cognitoErrorName, safeCognitoMessage, type CognitoPort } from "./cognito.js";
import { PRIVACY_VERSION, TERMS_VERSION } from "./legal.js";
import { isStrongPassword, passwordIssues } from "./password.js";
import type { UserStore } from "./store.js";
import { publicUser } from "./users.js";
import {
  emailIssue,
  normalizeCode,
  normalizeEmail,
  parseJsonBody,
  validateSignup,
  type FieldIssue,
} from "./validation.js";

export class AuthFailure extends Error {
  constructor(
    readonly code:
      | "VALIDATION_ERROR"
      | "UNAUTHENTICATED"
      | "FORBIDDEN"
      | "EMAIL_NOT_VERIFIED"
      | "NOT_FOUND"
      | "CONFLICT"
      | "BUSINESS_RULE"
      | "RATE_LIMITED"
      | "INTERNAL"
      | "UNAVAILABLE",
    readonly details: FieldIssue[] = [],
    readonly messageKey?: string,
    readonly cognitoErrorName?: string,
  ) {
    super(code);
  }
}

export type AuthRuntime = {
  cognito: CognitoPort;
  store: UserStore;
};

function clientMeta(event: APIGatewayProxyEvent): { ip: string | null; userAgent: string | null } {
  return {
    ip: event.requestContext.identity?.sourceIp ?? null,
    userAgent: headerValue(event.headers, "User-Agent") ?? event.requestContext.identity?.userAgent ?? null,
  };
}

function accessTokenFrom(event: APIGatewayProxyEvent): string | null {
  const header = headerValue(event.headers, "Authorization");
  if (!header) {
    return null;
  }
  const match = header.match(/^Bearer\s+(.+)$/i);
  return match?.[1]?.trim() || null;
}

function mapInvalidParameter(message: string): AuthFailure {
  const lower = message.toLowerCase();
  if (
    lower.includes("email alias") ||
    lower.includes("username cannot be of email format") ||
    lower.includes("configured for email alias")
  ) {
    return new AuthFailure("INTERNAL");
  }
  if (
    lower.includes("invalid email address format") ||
    lower.includes("invalid email format") ||
    (lower.includes("email") && lower.includes("format") && !lower.includes("username"))
  ) {
    return new AuthFailure("VALIDATION_ERROR", [{ field: "email", issue: "invalid" }], "invalid_email");
  }
  if (lower.includes("password")) {
    return new AuthFailure("VALIDATION_ERROR", [{ field: "password", issue: "policy" }], "password_policy");
  }
  if (lower.includes("code") || lower.includes("confirmation")) {
    return new AuthFailure("VALIDATION_ERROR", [{ field: "code", issue: "invalid" }], "invalid_code");
  }
  if (lower.includes("username")) {
    return new AuthFailure("INTERNAL");
  }
  return new AuthFailure("VALIDATION_ERROR", [{ field: "request", issue: "invalid_parameter" }], "invalid_parameter");
}

async function cognitoUsernameForEmail(runtime: AuthRuntime, email: string): Promise<string> {
  const user = await runtime.store.findUserByEmail(email);
  return user?.username ?? email;
}

export function mapCognito(error: unknown): AuthFailure {
  const name = cognitoErrorName(error);
  const safeMessage = safeCognitoMessage(cognitoErrorMessage(error));
  console.error("cognito_error", { name, message: safeMessage });
  switch (name) {
    case "UsernameExistsException":
      return new AuthFailure("CONFLICT", [{ field: "email", issue: "taken" }], "email_taken", name);
    case "InvalidPasswordException":
      return new AuthFailure("VALIDATION_ERROR", [{ field: "password", issue: "policy" }], "password_policy", name);
    case "InvalidParameterException": {
      const mapped = mapInvalidParameter(safeMessage);
      return new AuthFailure(mapped.code, mapped.details, mapped.messageKey, name);
    }
    case "CodeMismatchException":
    case "ExpiredCodeException":
      return new AuthFailure("VALIDATION_ERROR", [{ field: "code", issue: "invalid" }], "invalid_code", name);
    case "NotAuthorizedException":
    case "UserNotFoundException":
      return new AuthFailure("UNAUTHENTICATED", [], "invalid_credentials", name);
    case "UserNotConfirmedException":
      return new AuthFailure("EMAIL_NOT_VERIFIED", [], "email_not_verified", name);
    case "TooManyRequestsException":
    case "LimitExceededException":
    case "TooManyFailedAttemptsException":
      return new AuthFailure("RATE_LIMITED", [], undefined, name);
    case "CodeDeliveryFailureException":
      return new AuthFailure("UNAVAILABLE", [], undefined, name);
    default:
      return new AuthFailure("INTERNAL", [], undefined, name);
  }
}

export async function signup(runtime: AuthRuntime, event: APIGatewayProxyEvent) {
  const body = parseJsonBody(event.body);
  if (!body) {
    throw new AuthFailure("VALIDATION_ERROR", [{ field: "body", issue: "invalid_json" }]);
  }
  const validated = validateSignup(body);
  if (!validated.input) {
    const consentIssue = validated.issues.some(
      (issue) => issue.field === "termsAccepted" || issue.field === "privacyAccepted",
    );
    throw new AuthFailure(
      "VALIDATION_ERROR",
      validated.issues,
      consentIssue ? "terms_required" : undefined,
    );
  }
  const input = validated.input;
  const meta = clientMeta(event);

  const country = await runtime.store.getCountryPolicy(input.declaredCountry);
  if (country.appAccess === "blocked") {
    throw new AuthFailure("BUSINESS_RULE", [{ field: "declaredCountry", issue: "blocked" }], "country_blocked");
  }
  const age = evaluateAge(input.birthDate, country.minAppAge);
  if (!age.ok) {
    if (age.issue === "under_min_age") {
      throw new AuthFailure("BUSINESS_RULE", [{ field: "birthDate", issue: "under_min_age" }], "under_min_age");
    }
    throw new AuthFailure("VALIDATION_ERROR", [{ field: "birthDate", issue: age.issue }]);
  }
  const emailTaken = await runtime.store.findUserByEmail(input.email);
  if (emailTaken) {
    throw new AuthFailure("CONFLICT", [{ field: "email", issue: "taken" }], "email_taken");
  }
  const usernameTaken = await runtime.store.findUserByLogin(input.username);
  if (usernameTaken) {
    throw new AuthFailure("CONFLICT", [{ field: "username", issue: "taken" }], "username_taken");
  }
  const policy = { country, age };

  let sub: string;
  try {
    const created = await runtime.cognito.signUp({
      username: input.username,
      email: input.email,
      password: input.password,
      firstName: input.firstName,
      lastName: input.lastName,
    });
    sub = created.sub;
  } catch (error) {
    throw mapCognito(error);
  }

  try {
    const user = await runtime.store.insertSignup({
      cognitoSub: sub,
      email: input.email,
      firstName: input.firstName,
      lastName: input.lastName,
      username: input.username,
      birthDate: input.birthDate,
      ageBand: policy.age.ageBand,
      declaredCountry: input.declaredCountry,
      policyCountry: policy.country.countryCode,
      privacyRegime: policy.country.privacyRegime,
      locale: input.locale,
      termsVersion: TERMS_VERSION,
      privacyVersion: PRIVACY_VERSION,
      marketingOptIn: input.marketingOptIn,
      ip: meta.ip,
      userAgent: meta.userAgent,
    });
    return {
      userId: user.id,
      emailVerificationRequired: true,
    };
  } catch (error) {
    try {
      await runtime.cognito.adminDeleteUser(input.username);
    } catch {
      // keep original failure
    }
    if (error instanceof AuthFailure) {
      throw error;
    }
    const message = error instanceof Error ? error.message : "";
    if (message.includes("users_email") || message.includes("email")) {
      throw new AuthFailure("CONFLICT", [{ field: "email", issue: "taken" }], "email_taken");
    }
    if (message.includes("username")) {
      throw new AuthFailure("CONFLICT", [{ field: "username", issue: "taken" }], "username_taken");
    }
    throw new AuthFailure("INTERNAL");
  }
}

export async function verifyEmail(runtime: AuthRuntime, event: APIGatewayProxyEvent) {
  const body = parseJsonBody(event.body);
  const email = normalizeEmail(body?.email);
  const code = normalizeCode(body?.code);
  const emailProblem = emailIssue(body?.email);
  if (!email || !code) {
    throw new AuthFailure("VALIDATION_ERROR", [
      ...(emailProblem ? [{ field: "email", issue: emailProblem }] : []),
      ...(!code ? [{ field: "code", issue: "invalid" }] : []),
    ]);
  }
  const existing = await runtime.store.findUserByEmail(email);
  try {
    await runtime.cognito.confirmSignUp(existing?.username ?? email, code);
  } catch (error) {
    throw mapCognito(error);
  }
  const user = existing;
  if (user) {
    await runtime.store.markEmailVerified(user.id);
  }
  return { emailVerified: true };
}

export async function resendVerification(runtime: AuthRuntime, event: APIGatewayProxyEvent) {
  const body = parseJsonBody(event.body);
  const email = normalizeEmail(body?.email);
  if (!email) {
    throw new AuthFailure("VALIDATION_ERROR", [{ field: "email", issue: emailIssue(body?.email) ?? "invalid" }]);
  }
  try {
    await runtime.cognito.resendConfirmation(await cognitoUsernameForEmail(runtime, email));
  } catch (error) {
    const mapped = mapCognito(error);
    if (mapped.code === "RATE_LIMITED") {
      throw mapped;
    }
    // Generic success to avoid account enumeration.
  }
  return { sent: true };
}

export async function login(runtime: AuthRuntime, event: APIGatewayProxyEvent) {
  const body = parseJsonBody(event.body);
  const loginId = typeof body?.login === "string" ? body.login.trim() : typeof body?.email === "string" ? body.email.trim() : "";
  const password = typeof body?.password === "string" ? body.password : "";
  if (!loginId || !password) {
    throw new AuthFailure("VALIDATION_ERROR", [
      ...(!loginId ? [{ field: "login", issue: "required" }] : []),
      ...(!password ? [{ field: "password", issue: "required" }] : []),
    ]);
  }
  const meta = clientMeta(event);
  const user = await runtime.store.findUserByLogin(loginId);
  if (!user) {
    await runtime.store.recordLoginFailure(loginId.includes("@") ? loginId.toLowerCase() : null, meta.ip, meta.userAgent);
    throw new AuthFailure("UNAUTHENTICATED", [], "invalid_credentials");
  }
  if (user.status === "banned" || user.status === "deleted" || user.status === "pending_deletion") {
    throw new AuthFailure("FORBIDDEN");
  }
  if (!user.emailVerifiedAt) {
    throw new AuthFailure(
      "EMAIL_NOT_VERIFIED",
      [{ field: "email", issue: user.email }],
      "email_not_verified",
    );
  }

  try {
    const tokens = await runtime.cognito.initiatePasswordAuth(user.username, password);
    await runtime.store.recordLogin(user.id, tokens.refreshToken, meta.ip, meta.userAgent);
    return {
      accessToken: tokens.accessToken,
      idToken: tokens.idToken,
      refreshToken: tokens.refreshToken,
      expiresIn: tokens.expiresIn,
      user: {
        id: user.id,
        username: user.username,
        emailVerified: true,
        firstName: user.firstName,
        lastName: user.lastName,
        email: user.email,
      },
    };
  } catch (error) {
    if (error instanceof AuthFailure) {
      throw error;
    }
    const mapped = mapCognito(error);
    if (mapped.code === "UNAUTHENTICATED") {
      await runtime.store.recordLoginFailure(user.email, meta.ip, meta.userAgent);
    }
    throw mapped;
  }
}

export async function refresh(runtime: AuthRuntime, event: APIGatewayProxyEvent) {
  const body = parseJsonBody(event.body);
  const refreshToken = typeof body?.refreshToken === "string" ? body.refreshToken.trim() : "";
  if (!refreshToken) {
    throw new AuthFailure("VALIDATION_ERROR", [{ field: "refreshToken", issue: "required" }]);
  }
  try {
    const tokens = await runtime.cognito.refresh(refreshToken);
    return {
      accessToken: tokens.accessToken,
      idToken: tokens.idToken,
      refreshToken: tokens.refreshToken ?? refreshToken,
      expiresIn: tokens.expiresIn,
    };
  } catch (error) {
    throw mapCognito(error);
  }
}

export async function logout(runtime: AuthRuntime, event: APIGatewayProxyEvent) {
  const accessToken = accessTokenFrom(event);
  if (!accessToken) {
    throw new AuthFailure("UNAUTHENTICATED");
  }
  const sub =
    (event.requestContext.authorizer?.claims?.sub as string | undefined) ?? subFromJwt(accessToken);
  try {
    await runtime.cognito.globalSignOut(accessToken);
  } catch (error) {
    const mapped = mapCognito(error);
    if (mapped.code !== "UNAUTHENTICATED") {
      throw mapped;
    }
  }
  if (sub) {
    const meta = clientMeta(event);
    const user = await runtime.store.findUserBySub(sub);
    if (user) {
      await runtime.store.recordLogout(user.id, meta.ip, meta.userAgent);
    }
  }
  return { signedOut: true };
}

function subFromJwt(token: string): string | undefined {
  const payload = token.split(".")[1];
  if (!payload) {
    return undefined;
  }
  try {
    const json = JSON.parse(Buffer.from(payload, "base64url").toString("utf8")) as { sub?: string };
    return json.sub;
  } catch {
    return undefined;
  }
}

export async function forgotPassword(runtime: AuthRuntime, event: APIGatewayProxyEvent) {
  const body = parseJsonBody(event.body);
  const email = normalizeEmail(body?.email);
  if (!email) {
    throw new AuthFailure("VALIDATION_ERROR", [{ field: "email", issue: emailIssue(body?.email) ?? "invalid" }]);
  }
  try {
    await runtime.cognito.forgotPassword(await cognitoUsernameForEmail(runtime, email));
  } catch (error) {
    const mapped = mapCognito(error);
    if (mapped.code === "RATE_LIMITED") {
      throw mapped;
    }
  }
  return { sent: true };
}

export async function resetPassword(runtime: AuthRuntime, event: APIGatewayProxyEvent) {
  const body = parseJsonBody(event.body);
  const email = normalizeEmail(body?.email);
  const code = normalizeCode(body?.code);
  const newPassword = typeof body?.newPassword === "string" ? body.newPassword : "";
  const issues: FieldIssue[] = [];
  if (!email) issues.push({ field: "email", issue: emailIssue(body?.email) ?? "invalid" });
  if (!code) issues.push({ field: "code", issue: "invalid" });
  if (!newPassword) {
    issues.push({ field: "newPassword", issue: "required" });
  } else {
    for (const issue of passwordIssues(newPassword)) {
      issues.push({ field: "newPassword", issue });
    }
  }
  if (issues.length > 0 || !email || !code) {
    throw new AuthFailure("VALIDATION_ERROR", issues);
  }
  try {
    const cognitoUsername = await cognitoUsernameForEmail(runtime, email);
    await runtime.cognito.confirmForgotPassword(cognitoUsername, code, newPassword);
    await runtime.cognito.adminGlobalSignOut(cognitoUsername);
  } catch (error) {
    throw mapCognito(error);
  }
  const user = await runtime.store.findUserByEmail(email);
  if (user) {
    await runtime.store.recordPasswordReset(user.id);
  }
  return { reset: true };
}

export async function me(runtime: AuthRuntime, event: APIGatewayProxyEvent) {
  const sub =
    (event.requestContext.authorizer?.claims?.sub as string | undefined) ??
    (event.requestContext.authorizer?.jwt?.claims?.sub as string | undefined);
  if (!sub) {
    throw new AuthFailure("UNAUTHENTICATED");
  }
  const user = await runtime.store.findUserBySub(sub);
  if (!user) {
    throw new AuthFailure("NOT_FOUND");
  }
  return publicUser(user);
}

export function authFailureMessage(locale: Locale, error: AuthFailure, fallback: string): string {
  if (error.messageKey) {
    return localizedAuthMessage(locale, error.messageKey, fallback);
  }
  return fallback;
}
