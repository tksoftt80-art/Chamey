import { PRIVACY_VERSION, TERMS_VERSION } from "./legal.js";
import { isStrongPassword, passwordIssues } from "./password.js";

export type FieldIssue = { field: string; issue: string };

const USERNAME_RE = /^[a-z0-9](?:[a-z0-9._]{1,22}[a-z0-9])$/;
const NAME_RE = /^[\p{L}][\p{L}\s'.-]{0,49}$/u;
const COUNTRY_RE = /^[A-Z]{2}$/;
const CODE_RE = /^\d{6}$/;
const EMAIL_EDGE_WHITESPACE = /^[\s\u00A0\u200B\uFEFF]+|[\s\u00A0\u200B\uFEFF]+$/g;
const EMAIL_INNER_WHITESPACE = /[\s\u00A0\u200B\uFEFF]/;
const LOCAL_PART_RE = /^[a-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\.[a-z0-9!#$%&'*+/=?^_`{|}~-]+)*$/;
const DOMAIN_LABEL_RE = /^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$/;
const TLD_RE = /^(?:[a-z]{2,}|xn--[a-z0-9-]{2,})$/;

export function stripEmailEdges(value: string): string {
  return value.replace(EMAIL_EDGE_WHITESPACE, "").toLowerCase();
}

export function isValidEmail(email: string): boolean {
  if (email.length < 5 || email.length > 254 || EMAIL_INNER_WHITESPACE.test(email)) {
    return false;
  }
  const at = email.indexOf("@");
  if (at <= 0 || at !== email.lastIndexOf("@") || at === email.length - 1) {
    return false;
  }
  const local = email.slice(0, at);
  const domain = email.slice(at + 1);
  if (!LOCAL_PART_RE.test(local) || local.startsWith(".") || local.endsWith(".") || local.includes("..")) {
    return false;
  }
  if (domain.startsWith(".") || domain.endsWith(".") || domain.includes("..") || !domain.includes(".")) {
    return false;
  }
  const labels = domain.split(".");
  if (labels.some((label) => !DOMAIN_LABEL_RE.test(label))) {
    return false;
  }
  return TLD_RE.test(labels[labels.length - 1] ?? "");
}

export function emailIssue(value: unknown): "required" | "invalid" | null {
  if (typeof value !== "string" || stripEmailEdges(value) === "") {
    return "required";
  }
  return normalizeEmail(value) ? null : "invalid";
}

export function normalizeEmail(value: unknown): string | null {
  if (typeof value !== "string") {
    return null;
  }
  const email = stripEmailEdges(value);
  return isValidEmail(email) ? email : null;
}

export function normalizeUsername(value: unknown): string | null {
  if (typeof value !== "string") {
    return null;
  }
  const username = value.trim().toLowerCase();
  if (!USERNAME_RE.test(username) || username.includes("..") || username.includes("__")) {
    return null;
  }
  return username;
}

export function normalizeName(value: unknown): string | null {
  if (typeof value !== "string") {
    return null;
  }
  const name = value.trim().replace(/\s+/g, " ");
  if (!NAME_RE.test(name)) {
    return null;
  }
  return name;
}

export function normalizeCountry(value: unknown): string | null {
  if (typeof value !== "string") {
    return null;
  }
  const country = value.trim().toUpperCase();
  return COUNTRY_RE.test(country) ? country : null;
}

export function normalizeLocale(value: unknown): "en" | "ro" {
  if (typeof value === "string" && value.trim().toLowerCase().startsWith("ro")) {
    return "ro";
  }
  return "en";
}

export function normalizeCode(value: unknown): string | null {
  if (typeof value !== "string") {
    return null;
  }
  const code = value.trim();
  return CODE_RE.test(code) ? code : null;
}

export function readBirthDate(body: Record<string, unknown>): string | null {
  const raw = body.birthDate ?? body.dateOfBirth;
  return typeof raw === "string" ? raw.trim() : null;
}

export type SignupInput = {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  username: string;
  birthDate: string;
  declaredCountry: string;
  locale: "en" | "ro";
  acceptedTermsVersion: string;
  acceptedPrivacyVersion: string;
  marketingOptIn: boolean;
};

export function validateSignup(body: Record<string, unknown>): {
  input?: SignupInput;
  issues: FieldIssue[];
} {
  const issues: FieldIssue[] = [];
  const email = normalizeEmail(body.email);
  const emailProblem = emailIssue(body.email);
  if (emailProblem) {
    issues.push({ field: "email", issue: emailProblem });
  }

  const password = typeof body.password === "string" ? body.password : "";
  if (!password) {
    issues.push({ field: "password", issue: "required" });
  } else {
    for (const issue of passwordIssues(password)) {
      issues.push({ field: "password", issue });
    }
  }

  const firstName = normalizeName(body.firstName);
  if (!firstName) {
    issues.push({ field: "firstName", issue: "invalid" });
  }
  const lastName = normalizeName(body.lastName);
  if (!lastName) {
    issues.push({ field: "lastName", issue: "invalid" });
  }
  const username = normalizeUsername(body.username);
  if (!username) {
    issues.push({ field: "username", issue: "invalid" });
  }

  const birthDate = readBirthDate(body);
  if (!birthDate) {
    issues.push({ field: "birthDate", issue: "required" });
  }

  const declaredCountry = normalizeCountry(body.declaredCountry);
  if (!declaredCountry) {
    issues.push({ field: "declaredCountry", issue: "invalid" });
  }

  const termsAccepted = body.termsAccepted === true || body.acceptedTerms === true;
  const privacyAccepted = body.privacyAccepted === true || body.acceptedPrivacy === true;
  const acceptedTermsVersion =
    typeof body.acceptedTermsVersion === "string" ? body.acceptedTermsVersion.trim() : "";
  const acceptedPrivacyVersion =
    typeof body.acceptedPrivacyVersion === "string"
      ? body.acceptedPrivacyVersion.trim()
      : typeof body.privacyVersion === "string"
        ? body.privacyVersion.trim()
        : "";

  if (!termsAccepted) {
    issues.push({ field: "termsAccepted", issue: "required" });
  }
  if (!privacyAccepted) {
    issues.push({ field: "privacyAccepted", issue: "required" });
  }
  if (acceptedTermsVersion !== TERMS_VERSION) {
    issues.push({ field: "acceptedTermsVersion", issue: acceptedTermsVersion ? "mismatch" : "required" });
  }
  if (!acceptedPrivacyVersion) {
    issues.push({ field: "acceptedPrivacyVersion", issue: "required" });
  } else if (acceptedPrivacyVersion !== PRIVACY_VERSION) {
    issues.push({ field: "acceptedPrivacyVersion", issue: "mismatch" });
  }

  if (issues.length > 0 || !email || !firstName || !lastName || !username || !birthDate || !declaredCountry) {
    return { issues };
  }
  if (!isStrongPassword(password)) {
    return { issues };
  }

  return {
    issues: [],
    input: {
      email,
      password,
      firstName,
      lastName,
      username,
      birthDate,
      declaredCountry,
      locale: normalizeLocale(body.locale),
      acceptedTermsVersion,
      acceptedPrivacyVersion,
      marketingOptIn: body.marketingOptIn === true,
    },
  };
}

export function parseJsonBody(raw: string | null): Record<string, unknown> | null {
  if (!raw) {
    return null;
  }
  try {
    const parsed = JSON.parse(raw) as unknown;
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
      return null;
    }
    return parsed as Record<string, unknown>;
  } catch {
    return null;
  }
}
