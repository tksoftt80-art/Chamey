import assert from "node:assert/strict";
import { describe, it } from "node:test";
import type { CognitoPort } from "../src/auth/cognito.js";
import { createMemoryStore } from "../src/auth/memory-store.js";
import {
  AuthFailure,
  login,
  logout,
  resetPassword,
  signup,
  verifyEmail,
} from "../src/auth/service.js";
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

  it("requires a bearer token for logout", async () => {
    const store = createMemoryStore();
    await assert.rejects(
      () => logout({ cognito: cognitoMock(), store }, apiEventWithBody("/v1/auth/logout", {})),
      (error: unknown) => error instanceof AuthFailure && error.code === "UNAUTHENTICATED",
    );
  });
});
