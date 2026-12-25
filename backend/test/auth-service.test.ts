import assert from "node:assert/strict";
import { describe, it } from "node:test";
import type { CognitoPort } from "../src/auth/cognito.js";
import { createMemoryStore } from "../src/auth/memory-store.js";
import {
  AuthFailure,
  forgotPassword,
  login,
  logout,
  mapCognito,
  resetPassword,
  signup,
  verifyEmail,
} from "../src/auth/service.js";
import { authFailure } from "../src/http/auth-response.js";
import { apiEventWithBody } from "./helpers.js";

function cognitoMock(overrides: Partial<CognitoPort> = {}): CognitoPort {
  return {
    async signUp() {
      return { sub: "sub-ana", userConfirmed: false };
    },
    async confirmSignUp() {},
    async resendConfirmation() {},
    async initiatePasswordAuth() {
      return {
        accessToken: "access",
        idToken: "id",
        refreshToken: "refresh",
        expiresIn: 3600,
      };
    },
    async refresh() {
      return { accessToken: "access2", idToken: "id2", expiresIn: 3600 };
    },
    async globalSignOut() {},
    async forgotPassword() {},
    async confirmForgotPassword() {},
    async adminGlobalSignOut() {},
    async adminDeleteUser() {},
    ...overrides,
  };
}

const signupBody = {
  email: "ana@example.com",
  password: "ParolaLunga1",
  firstName: "Ana",
  lastName: "Pop",
  username: "ana.pop",
  birthDate: "1998-04-12",
  declaredCountry: "RO",
  locale: "ro",
  acceptedTermsVersion: "2026-12-01",
  acceptedPrivacyVersion: "2026-12-01",
  termsAccepted: true,
  privacyAccepted: true,
};

describe("auth service", () => {
  it("creates a pending user after Cognito signup", async () => {
    const store = createMemoryStore();
    const result = await signup(
      { cognito: cognitoMock(), store },
      apiEventWithBody("/v1/auth/signup", signupBody, { "Accept-Language": "ro" }),
    );
    assert.equal(result.emailVerificationRequired, true);
    assert.equal(store.users[0]?.status, "pending_verification");
    assert.equal(store.users[0]?.firstName, "Ana");
  });

  it("rejects under-16 signup with BUSINESS_RULE", async () => {
    const store = createMemoryStore();
    await assert.rejects(
      () =>
        signup(
          { cognito: cognitoMock(), store },
          apiEventWithBody("/v1/auth/signup", { ...signupBody, birthDate: "2015-01-01" }),
        ),
      (error: unknown) => error instanceof AuthFailure && error.code === "BUSINESS_RULE",
    );
    assert.equal(store.users.length, 0);
  });

  it("marks email verified after Cognito confirm", async () => {
    const store = createMemoryStore();
    const runtime = { cognito: cognitoMock(), store };
    await signup(runtime, apiEventWithBody("/v1/auth/signup", signupBody));
    await verifyEmail(
      runtime,
      apiEventWithBody("/v1/auth/verify-email", { email: "ana@example.com", code: "123456" }),
    );
    assert.equal(store.users[0]?.status, "active");
    assert.ok(store.users[0]?.emailVerifiedAt);
  });

  it("blocks login until email is verified", async () => {
    const store = createMemoryStore();
    const runtime = { cognito: cognitoMock(), store };
    await signup(runtime, apiEventWithBody("/v1/auth/signup", signupBody));
    await assert.rejects(
      () =>
        login(
          runtime,
          apiEventWithBody("/v1/auth/login", { login: "ana.pop", password: "ParolaLunga1" }),
        ),
      (error: unknown) => error instanceof AuthFailure && error.code === "EMAIL_NOT_VERIFIED",
    );
  });

  it("returns tokens after verified login", async () => {
    const store = createMemoryStore();
    const runtime = { cognito: cognitoMock(), store };
    await signup(runtime, apiEventWithBody("/v1/auth/signup", signupBody));
    await verifyEmail(
      runtime,
      apiEventWithBody("/v1/auth/verify-email", { email: "ana@example.com", code: "123456" }),
    );
    const result = await login(
      runtime,
      apiEventWithBody("/v1/auth/login", { login: "ana@example.com", password: "ParolaLunga1" }),
    );
    assert.equal(result.accessToken, "access");
    assert.equal(result.user.username, "ana.pop");
  });

  it("maps Cognito invalid password on reset", async () => {
    const store = createMemoryStore();
    await assert.rejects(
      () =>
        resetPassword(
          { cognito: cognitoMock(), store },
          apiEventWithBody("/v1/auth/reset-password", {
            email: "ana@example.com",
            code: "123456",
            newPassword: "weak",
          }),
        ),
      (error: unknown) => error instanceof AuthFailure && error.code === "VALIDATION_ERROR",
    );
  });

  it("creates a pending user for the reported owner signup payload", async () => {
    const store = createMemoryStore();
    const result = await signup(
      { cognito: cognitoMock(), store },
      apiEventWithBody("/v1/auth/signup", {
        email: "tksoft80@gmail.com",
        password: "ParolaLunga1",
        firstName: "Tudor",
        lastName: "Soft",
        username: "tksoft80",
        birthDate: "2002-12-25",
        declaredCountry: "RO",
        locale: "ro",
        acceptedTermsVersion: "2026-12-01",
        acceptedPrivacyVersion: "2026-12-01",
        termsAccepted: true,
        privacyAccepted: true,
      }),
    );
    assert.equal(result.emailVerificationRequired, true);
    assert.equal(store.users[0]?.email, "tksoft80@gmail.com");
  });

  it("maps Cognito InvalidPasswordException to a localized password policy error", () => {
    const error = Object.assign(new Error("Password did not conform with policy"), {
      name: "InvalidPasswordException",
    });
    const mapped = mapCognito(error);
    assert.equal(mapped.code, "VALIDATION_ERROR");
    assert.deepEqual(mapped.details, [{ field: "password", issue: "policy" }]);
    assert.equal(mapped.messageKey, "password_policy");
    const ro = JSON.parse(authFailure(mapped, "req-ro", "ro").body) as { error: { message: string } };
    const en = JSON.parse(authFailure(mapped, "req-en", "en").body) as { error: { message: string } };
    assert.match(ro.error.message, /cel puțin 10 caractere/);
    assert.match(en.error.message, /at least 10 characters/);
  });

  it("maps Cognito InvalidParameterException to the actual field", () => {
    const emailError = Object.assign(new Error("Invalid email address format."), {
      name: "InvalidParameterException",
    });
    const mapped = mapCognito(emailError);
    assert.equal(mapped.code, "VALIDATION_ERROR");
    assert.deepEqual(mapped.details, [{ field: "email", issue: "invalid" }]);
    assert.equal(mapped.messageKey, "invalid_email");
    const ro = JSON.parse(authFailure(mapped, "req-email", "ro").body) as { error: { message: string } };
    assert.equal(ro.error.message, "Introdu o adresă de email validă.");
  });

  it("does not blame the user email for a Cognito alias configuration error", () => {
    const aliasError = Object.assign(
      new Error("Username cannot be of email format, since user pool is configured for email alias."),
      { name: "InvalidParameterException" },
    );
    const mapped = mapCognito(aliasError);
    assert.equal(mapped.code, "INTERNAL");
    assert.deepEqual(mapped.details, []);
  });

  it("passes the non-email username to Cognito for signup, verify, login, forgot and reset", async () => {
    const seen: string[] = [];
    const store = createMemoryStore();
    const runtime = {
      cognito: cognitoMock({
        async signUp(input) {
          seen.push(`signup:${input.username}`);
          assert.equal(input.username.includes("@"), false);
          assert.equal(input.email, "ana@example.com");
          return { sub: "sub-ana", userConfirmed: false };
        },
        async confirmSignUp(username) {
          seen.push(`confirm:${username}`);
        },
        async initiatePasswordAuth(username) {
          seen.push(`login:${username}`);
          return { accessToken: "access", idToken: "id", refreshToken: "refresh", expiresIn: 3600 };
        },
        async forgotPassword(username) {
          seen.push(`forgot:${username}`);
        },
        async confirmForgotPassword(username) {
          seen.push(`reset:${username}`);
        },
        async adminGlobalSignOut(username) {
          seen.push(`signout:${username}`);
        },
      }),
      store,
    };
    await signup(runtime, apiEventWithBody("/v1/auth/signup", signupBody));
    await verifyEmail(runtime, apiEventWithBody("/v1/auth/verify-email", { email: "ana@example.com", code: "123456" }));
    await login(runtime, apiEventWithBody("/v1/auth/login", { login: "ana@example.com", password: "ParolaLunga1" }));
    await forgotPassword(runtime, apiEventWithBody("/v1/auth/forgot-password", { email: "ana@example.com" }));
    await resetPassword(
      runtime,
      apiEventWithBody("/v1/auth/reset-password", {
        email: "ana@example.com",
        code: "123456",
        newPassword: "ParolaNoua12",
      }),
    );
    assert.deepEqual(seen, [
      "signup:ana.pop",
      "confirm:ana.pop",
      "login:ana.pop",
      "forgot:ana.pop",
      "reset:ana.pop",
      "signout:ana.pop",
    ]);
  });

  it("returns CONFLICT when the email is already registered", async () => {
    const store = createMemoryStore();
    const runtime = { cognito: cognitoMock(), store };
    await signup(runtime, apiEventWithBody("/v1/auth/signup", signupBody));
    await assert.rejects(
      () => signup(runtime, apiEventWithBody("/v1/auth/signup", { ...signupBody, username: "ana.two" })),
      (error: unknown) =>
        error instanceof AuthFailure &&
        error.code === "CONFLICT" &&
        error.messageKey === "email_taken" &&
        error.details.some((detail) => detail.field === "email" && detail.issue === "taken"),
    );
  });

  it("logs in with username after verification and rejects a wrong password", async () => {
    const store = createMemoryStore();
    const runtime = {
      cognito: cognitoMock({
        async initiatePasswordAuth(_email, password) {
          if (password !== "ParolaLunga1") {
            throw Object.assign(new Error("Incorrect username or password."), { name: "NotAuthorizedException" });
          }
          return { accessToken: "access", idToken: "id", refreshToken: "refresh", expiresIn: 3600 };
        },
      }),
      store,
    };
    await signup(runtime, apiEventWithBody("/v1/auth/signup", signupBody));
    await verifyEmail(runtime, apiEventWithBody("/v1/auth/verify-email", { email: "ana@example.com", code: "123456" }));
    const byUsername = await login(
      runtime,
      apiEventWithBody("/v1/auth/login", { login: "ana.pop", password: "ParolaLunga1" }),
    );
    assert.equal(byUsername.user.username, "ana.pop");
    await assert.rejects(
      () => login(runtime, apiEventWithBody("/v1/auth/login", { login: "ana@example.com", password: "WrongPass1" })),
      (error: unknown) => error instanceof AuthFailure && error.code === "UNAUTHENTICATED",
    );
  });

  it("sends a forgot-password code and resets with a valid password", async () => {
    const store = createMemoryStore();
    const runtime = { cognito: cognitoMock(), store };
    await signup(runtime, apiEventWithBody("/v1/auth/signup", signupBody));
    const forgot = await forgotPassword(
      runtime,
      apiEventWithBody("/v1/auth/forgot-password", { email: "ana@example.com" }),
    );
    assert.equal(forgot.sent, true);
    const reset = await resetPassword(
      runtime,
      apiEventWithBody("/v1/auth/reset-password", {
        email: "ana@example.com",
        code: "123456",
        newPassword: "ParolaNoua12",
      }),
    );
    assert.equal(reset.reset, true);
  });

  it("requires a bearer token for logout", async () => {
    const store = createMemoryStore();
    await assert.rejects(
      () => logout({ cognito: cognitoMock(), store }, apiEventWithBody("/v1/auth/logout", {})),
      (error: unknown) => error instanceof AuthFailure && error.code === "UNAUTHENTICATED",
    );
  });
});
