export type Locale = "en" | "ro";

const SUPPORTED: ReadonlySet<string> = new Set(["en", "ro"]);

export function resolveLocale(acceptLanguage: string | undefined): Locale {
  if (!acceptLanguage) {
    return "en";
  }

  const candidates = acceptLanguage
    .split(",")
    .map((part) => part.trim().split(";")[0]?.toLowerCase() ?? "")
    .filter(Boolean);

  for (const candidate of candidates) {
    const primary = candidate.split("-")[0] ?? candidate;
    if (SUPPORTED.has(primary)) {
      return primary as Locale;
    }
  }

  return "en";
}

export function headerValue(
  headers: Record<string, string | undefined> | null | undefined,
  name: string,
): string | undefined {
  if (!headers) {
    return undefined;
  }
  const target = name.toLowerCase();
  for (const [key, value] of Object.entries(headers)) {
    if (key.toLowerCase() === target && value) {
      return value;
    }
  }
  return undefined;
}
