export type PasswordIssue =
  | "too_short"
  | "missing_lowercase"
  | "missing_digit"
  | "too_long";

export const PASSWORD_MIN_LENGTH = 10;
export const PASSWORD_MAX_LENGTH = 256;

export function passwordIssues(password: string): PasswordIssue[] {
  const issues: PasswordIssue[] = [];
  if (password.length < PASSWORD_MIN_LENGTH) {
    issues.push("too_short");
  }
  if (password.length > PASSWORD_MAX_LENGTH) {
    issues.push("too_long");
  }
  if (!/[a-z]/.test(password)) {
    issues.push("missing_lowercase");
  }
  if (!/[0-9]/.test(password)) {
    issues.push("missing_digit");
  }
  return issues;
}

export function isStrongPassword(password: string): boolean {
  return passwordIssues(password).length === 0;
}
