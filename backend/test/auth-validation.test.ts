import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { evaluateAge } from "../src/auth/age.js";
import { passwordIssues } from "../src/auth/password.js";
import { emailIssue, normalizeEmail, validateSignup } from "../src/auth/validation.js";

const validSignup = {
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
  marketingOptIn: false,
};

describe("age gate", () => {
  it("rejects users younger than 16", () => {
    const result = evaluateAge("2012-12-26", 16, new Date("2026-12-25T00:00:00Z"));
    assert.equal(result.ok, false);
    if (!result.ok) {
      assert.equal(result.issue, "under_min_age");
    }
  });

  it("accepts a 16th birthday and marks teen", () => {
    const result = evaluateAge("2010-12-25", 16, new Date("2026-12-25T00:00:00Z"));
    assert.equal(result.ok, true);
    if (result.ok) {
      assert.equal(result.age, 16);
      assert.equal(result.ageBand, "teen");
    }
  });

  it("marks 18+ as adult", () => {
    const result = evaluateAge("2008-12-25", 16, new Date("2026-12-25T00:00:00Z"));
    assert.equal(result.ok, true);
    if (result.ok) {
      assert.equal(result.ageBand, "adult");
    }
  });
});

describe("password rules", () => {
  it("matches Cognito policy: min 10, lowercase, digit", () => {
    assert.deepEqual(passwordIssues("short1"), ["too_short"]);
    assert.ok(passwordIssues("PAROLALUNGA1").includes("missing_lowercase"));
    assert.ok(passwordIssues("ParolaLunga").includes("missing_digit"));
    assert.deepEqual(passwordIssues("ParolaLunga1"), []);
  });

  it("rejects leading or trailing whitespace and passwords longer than 256", () => {
    assert.ok(passwordIssues(" ParolaLunga1").includes("whitespace"));
    assert.ok(passwordIssues("ParolaLunga1 ").includes("whitespace"));
    assert.ok(passwordIssues(`${"a".repeat(256)}1`).includes("too_long"));
  });
});

describe("email validation", () => {
  const valid = [
    "user@gmail.com",
    "user123@gmail.com",
    "user.name@outlook.com",
    "user+test@gmail.com",
    "user@company.co.uk",
    "  user@gmail.com  ",
    "\u00A0user@gmail.com\u200B",
  ];
  for (const email of valid) {
    it(`accepts ${JSON.stringify(email)}`, () => {
      assert.equal(emailIssue(email), null);
      assert.equal(normalizeEmail(email), email.trim().replace(/^[\s\u00A0\u200B\uFEFF]+|[\s\u00A0\u200B\uFEFF]+$/g, "").toLowerCase());
    });
  }

  it("rejects addresses without @", () => {
    assert.equal(emailIssue("usergmail.com"), "invalid");
  });

  it("rejects addresses without a domain or TLD", () => {
    assert.equal(emailIssue("user@"), "invalid");
    assert.equal(emailIssue("user@domain"), "invalid");
  });

  it("rejects empty email fields", () => {
    assert.equal(emailIssue(""), "required");
    assert.equal(emailIssue("   "), "required");
    assert.equal(emailIssue("\u00A0\u200B"), "required");
  });

  it("rejects consecutive or edge dots and inner whitespace", () => {
    assert.equal(emailIssue("user..name@gmail.com"), "invalid");
    assert.equal(emailIssue(".user@gmail.com"), "invalid");
    assert.equal(emailIssue("user.@gmail.com"), "invalid");
    assert.equal(emailIssue("user@gmail..com"), "invalid");
    assert.equal(emailIssue("user @gmail.com"), "invalid");
  });
});

describe("signup validation", () => {
  it("accepts a complete payload", () => {
    const result = validateSignup(validSignup);
    assert.equal(result.issues.length, 0);
    assert.equal(result.input?.email, "ana@example.com");
  });

  it("rejects missing consent", () => {
    const result = validateSignup({ ...validSignup, termsAccepted: false, privacyAccepted: false });
    assert.ok(result.issues.some((issue) => issue.field === "termsAccepted"));
    assert.ok(result.issues.some((issue) => issue.field === "privacyAccepted"));
  });

  it("accepts dateOfBirth as an alias of birthDate", () => {
    const { birthDate: _, ...rest } = validSignup;
    const result = validateSignup({ ...rest, dateOfBirth: "1998-04-12" });
    assert.equal(result.input?.birthDate, "1998-04-12");
  });

  it("accepts the reported owner signup payload", () => {
    const result = validateSignup({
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
    });
    assert.equal(result.issues.length, 0);
    assert.equal(result.input?.email, "tksoft80@gmail.com");
    assert.equal(result.input?.declaredCountry, "RO");
    assert.equal(result.input?.birthDate, "2002-12-25");
  });

  it("rejects invalid email, names, username, country, birth date and password fields", () => {
    const result = validateSignup({
      ...validSignup,
      email: "not-an-email",
      password: " ParolaLunga1",
      firstName: "Ana1",
      lastName: "Pop@",
      username: "A",
      birthDate: "",
      declaredCountry: "ROM",
      termsAccepted: false,
      privacyAccepted: false,
    });
    const fields = result.issues.map((issue) => `${issue.field}:${issue.issue}`);
    assert.ok(fields.includes("email:invalid"));
    assert.ok(fields.includes("password:whitespace"));
    assert.ok(fields.includes("firstName:invalid"));
    assert.ok(fields.includes("lastName:invalid"));
    assert.ok(fields.includes("username:invalid"));
    assert.ok(fields.includes("birthDate:required"));
    assert.ok(fields.includes("declaredCountry:invalid"));
    assert.ok(fields.includes("termsAccepted:required"));
    assert.ok(fields.includes("privacyAccepted:required"));
  });

  it("marks an empty signup email as required", () => {
    const result = validateSignup({ ...validSignup, email: "   " });
    assert.ok(result.issues.some((issue) => issue.field === "email" && issue.issue === "required"));
  });
});
