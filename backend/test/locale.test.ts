import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { resolveLocale } from "../src/http/locale.js";

describe("resolveLocale", () => {
  it("prefers Romanian when requested", () => {
    assert.equal(resolveLocale("ro-RO,ro;q=0.9,en;q=0.8"), "ro");
  });

  it("falls back to English", () => {
    assert.equal(resolveLocale("fr-FR,fr;q=0.9"), "en");
    assert.equal(resolveLocale(undefined), "en");
  });
});
