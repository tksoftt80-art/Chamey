import type { LimitViolation } from "./limits.js";

export class MediaFailure extends Error {
  constructor(
    readonly code:
      | "VALIDATION_ERROR"
      | "UNAUTHENTICATED"
      | "FORBIDDEN"
      | "NOT_FOUND"
      | "CONFLICT"
      | "BUSINESS_RULE"
      | "RATE_LIMITED"
      | "INTERNAL"
      | "UNAVAILABLE",
    readonly details: LimitViolation[] = [],
    readonly messageKey?: string,
  ) {
    super(code);
  }
}

export const MEDIA_MESSAGES: Record<"en" | "ro", Record<string, string>> = {
  en: {
    in_app_max_8_min: "In-app recording cannot exceed 8 minutes.",
    import_max_1_hour: "Imported videos cannot exceed 1 hour.",
    import_max_8_gb: "Imported videos cannot exceed 8 GB.",
    sound_reuse_disabled: "The creator turned off reuse for this sound.",
    sound_copyright_blocked: "This sound cannot be reused because of a copyright match.",
    sound_blocked: "This sound is blocked.",
    captions_owner_only: "Only the creator can edit live captions.",
    download_unavailable: "The watermarked download is not ready yet.",
  },
  ro: {
    in_app_max_8_min: "Filmarea din aplicație nu poate depăși 8 minute.",
    import_max_1_hour: "Clipurile importate nu pot depăși 1 oră.",
    import_max_8_gb: "Clipurile importate nu pot depăși 8 GB.",
    sound_reuse_disabled: "Creatorul a oprit refolosirea acestui sunet.",
    sound_copyright_blocked: "Acest sunet nu poate fi refolosit din cauza unui match de copyright.",
    sound_blocked: "Acest sunet este blocat.",
    captions_owner_only: "Doar creatorul poate edita subtitrările vii.",
    download_unavailable: "Descărcarea cu semn Chamey nu este încă gata.",
  },
};
