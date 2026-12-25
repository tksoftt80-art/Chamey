import type { Locale } from "./locale.js";

export type AuthErrorCode =
  | "VALIDATION_ERROR"
  | "UNAUTHENTICATED"
  | "FORBIDDEN"
  | "EMAIL_NOT_VERIFIED"
  | "NOT_FOUND"
  | "CONFLICT"
  | "BUSINESS_RULE"
  | "RATE_LIMITED"
  | "INTERNAL"
  | "UNAVAILABLE";

export const AUTH_STATUS_BY_CODE: Record<AuthErrorCode, number> = {
  VALIDATION_ERROR: 400,
  UNAUTHENTICATED: 401,
  FORBIDDEN: 403,
  EMAIL_NOT_VERIFIED: 403,
  NOT_FOUND: 404,
  CONFLICT: 409,
  BUSINESS_RULE: 422,
  RATE_LIMITED: 429,
  INTERNAL: 500,
  UNAVAILABLE: 503,
};

const AUTH_MESSAGES: Record<Locale, Record<string, string>> = {
  en: {
    invalid_credentials: "Email or password is incorrect.",
    email_not_verified: "Verify your email before signing in.",
    under_min_age: "You must be at least 16 years old to create a Chamey account.",
    country_blocked: "Chamey is not available in this country.",
    email_taken: "An account with this email already exists.",
    username_taken: "This username is already taken.",
    invalid_code: "The verification code is invalid or expired.",
    password_reset_done: "Password updated. Sign in with your new password.",
    terms_required: "You must accept the Terms and Privacy Policy.",
    password_policy:
      "Password must be at least 10 characters, include a lowercase letter and a digit, and must not start or end with a space.",
    invalid_email: "Enter a valid email address.",
    invalid_parameter: "One of the submitted fields is invalid.",
  },
  ro: {
    invalid_credentials: "Emailul sau parola sunt greșite.",
    email_not_verified: "Verifică emailul înainte de autentificare.",
    under_min_age: "Trebuie să ai cel puțin 16 ani ca să creezi un cont Chamey.",
    country_blocked: "Chamey nu este disponibil în această țară.",
    email_taken: "Există deja un cont cu acest email.",
    username_taken: "Acest username este deja folosit.",
    invalid_code: "Codul de verificare este invalid sau a expirat.",
    password_reset_done: "Parola a fost actualizată. Autentifică-te cu parola nouă.",
    terms_required: "Trebuie să accepți Termenii și Politica de confidențialitate.",
    password_policy:
      "Parola trebuie să aibă cel puțin 10 caractere, o literă mică și o cifră, fără spații la început sau la sfârșit.",
    invalid_email: "Introdu o adresă de email validă.",
    invalid_parameter: "Unul dintre câmpurile trimise nu este valid.",
  },
};

export function localizedAuthMessage(locale: Locale, key: string, fallback: string): string {
  return AUTH_MESSAGES[locale][key] ?? fallback;
}
