import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { handler } from "../src/handlers/health.js";
import { apiEvent } from "./helpers.js";

describe("GET /v1/health", () => {
  it("returns a public ok payload without internal data", async () => {
    const result = await handler(apiEvent("/v1/health", { "X-Request-Id": "req-health-1" }));
    assert.equal(result.statusCode, 200);
    const body = JSON.parse(result.body) as {
      data: Record<string, unknown>;
      meta: { requestId: string };
    };
    assert.deepEqual(body.data, { status: "ok" });
    assert.equal(body.meta.requestId, "req-health-1");
    assert.equal(result.headers?.["x-request-id"], "req-health-1");
    assert.equal("region" in body.data, false);
    assert.equal("version" in body.data, false);
  });
});
