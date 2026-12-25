import { ADULT_AGE, GLOBAL_MIN_APP_AGE, MAX_PLAUSIBLE_AGE } from "./legal.js";

export type AgeBand = "teen" | "adult";

export type AgeCheck =
  | { ok: true; age: number; ageBand: AgeBand }
  | { ok: false; issue: "invalid_date" | "future_date" | "implausible_age" | "under_min_age"; age?: number };

const DATE_RE = /^\d{4}-\d{2}-\d{2}$/;

export function parseIsoDate(value: string): Date | null {
  if (!DATE_RE.test(value)) {
    return null;
  }
  const [yearRaw, monthRaw, dayRaw] = value.split("-");
  const year = Number(yearRaw);
  const month = Number(monthRaw);
  const day = Number(dayRaw);
  const date = new Date(Date.UTC(year, month - 1, day));
  if (
    date.getUTCFullYear() !== year ||
    date.getUTCMonth() !== month - 1 ||
    date.getUTCDate() !== day
  ) {
    return null;
  }
  return date;
}

export function ageInYears(birthDate: Date, now: Date = new Date()): number {
  let age = now.getUTCFullYear() - birthDate.getUTCFullYear();
  const monthDelta = now.getUTCMonth() - birthDate.getUTCMonth();
  if (monthDelta < 0 || (monthDelta === 0 && now.getUTCDate() < birthDate.getUTCDate())) {
    age -= 1;
  }
  return age;
}

export function evaluateAge(
  birthDateRaw: string,
  minAppAge: number = GLOBAL_MIN_APP_AGE,
  now: Date = new Date(),
): AgeCheck {
  const birthDate = parseIsoDate(birthDateRaw);
  if (!birthDate) {
    return { ok: false, issue: "invalid_date" };
  }
  if (birthDate.getTime() > now.getTime()) {
    return { ok: false, issue: "future_date" };
  }
  const age = ageInYears(birthDate, now);
  if (age > MAX_PLAUSIBLE_AGE) {
    return { ok: false, issue: "implausible_age", age };
  }
  const threshold = Math.max(GLOBAL_MIN_APP_AGE, minAppAge);
  if (age < threshold) {
    return { ok: false, issue: "under_min_age", age };
  }
  return {
    ok: true,
    age,
    ageBand: age >= ADULT_AGE ? "adult" : "teen",
  };
}
