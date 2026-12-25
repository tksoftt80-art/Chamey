import assert from "node:assert/strict";
import { afterEach, describe, it } from "node:test";
import { handler } from "../src/handlers/config.js";
import { apiEvent, STAGE1_ENV } from "./helpers.js";

const ORIGINAL_ENV = { ...process.env };

afterEach(() => {
  for (const key of Object.keys(process.env)) {
    if (!(key in ORIGINAL_ENV)) {
      delete process.env[key];
    }
  }
  Object.assign(process.env, ORIGINAL_ENV);
});

describe("GET /v1/config", () => {
  it("returns remote config from environment", async () => {
    Object.assign(process.env, STAGE1_ENV);
    const result = await handler(
      apiEvent("/v1/config", {
        "Accept-Language": "ro-RO,ro;q=0.9",
        "X-Request-Id": "req-config-1",
      }),
    );
    assert.equal(result.statusCode, 200);
    const body = JSON.parse(result.body) as {
      data: {
        applicationId: string;
        minAppVersion: string;
        locales: { enabled: string[]; fallback: string };
        upload: { inAppMaxDurationMs: number; importMaxDurationMs: number; importMaxBytes: number };
        gifts: { confirmationThresholdCoins: number };
        featureFlags: { accounts: boolean; feed: boolean; upload: boolean };
        legal: { termsVersion: string; privacyVersion: string };
      };
      meta: { requestId: string };
    };
    assert.equal(body.data.applicationId, "app.chamey.android");
    assert.equal(body.data.minAppVersion, "0.1.0");
    assert.deepEqual(body.data.locales.enabled, ["en", "ro"]);
    assert.equal(body.data.upload.inAppMaxDurationMs, 480000);
    assert.equal(body.data.upload.importMaxDurationMs, 3600000);
    assert.equal(body.data.upload.importMaxBytes, 8589934592);
    assert.equal(body.data.gifts.confirmationThresholdCoins, 100);
    assert.equal(body.data.featureFlags.accounts, true);
    assert.equal(body.data.featureFlags.feed, false);
    assert.equal(body.data.featureFlags.upload, true);
    assert.equal(body.data.legal.termsVersion, "2026-12-01");
    assert.equal(body.data.legal.privacyVersion, "2026-12-01");
    assert.equal(body.meta.requestId, "req-config-1");
  });

  it("fails closed when required config is missing", async () => {
    for (const key of Object.keys(STAGE1_ENV)) {
      delete process.env[key];
    }
    const result = await handler(apiEvent("/v1/config", { "Accept-Language": "ro" }));
    assert.equal(result.statusCode, 503);
    const body = JSON.parse(result.body) as { error: { code: string; message: string } };
    assert.equal(body.error.code, "UNAVAILABLE");
    assert.equal(body.error.message, "Serviciul este temporar indisponibil.");
  });
});
