export const IN_APP_MAX_DURATION_MS = 480_000;
export const IMPORT_MAX_DURATION_MS = 3_600_000;
export const IMPORT_MAX_BYTES = 8_589_934_592;
export const MULTIPART_PART_SIZE_BYTES = 8_388_608;
export const UPLOAD_SESSION_TTL_MS = 48 * 60 * 60 * 1000;
export const UPLOAD_INIT_HOURLY_LIMIT = 10;
export const ALLOWED_MIME_TYPES = new Set([
  "video/mp4",
  "video/quicktime",
  "video/webm",
  "video/3gpp",
]);

export type UploadSource = "in_app" | "import";

export type UploadInitInput = {
  filename: string;
  mimeType: string;
  byteSize: number;
  durationMs: number;
  width?: number | undefined;
  height?: number | undefined;
  source: UploadSource;
};

export type LimitViolation = {
  field: string;
  issue: string;
};

export function validateUploadLimits(input: UploadInitInput): LimitViolation[] {
  const issues: LimitViolation[] = [];
  if (!input.filename.trim()) {
    issues.push({ field: "filename", issue: "required" });
  }
  if (!ALLOWED_MIME_TYPES.has(input.mimeType)) {
    issues.push({ field: "mimeType", issue: "unsupported" });
  }
  if (!Number.isFinite(input.byteSize) || input.byteSize <= 0) {
    issues.push({ field: "byteSize", issue: "invalid" });
  }
  if (!Number.isFinite(input.durationMs) || input.durationMs <= 0) {
    issues.push({ field: "durationMs", issue: "invalid" });
  }
  if (input.source !== "in_app" && input.source !== "import") {
    issues.push({ field: "source", issue: "invalid" });
  }
  if (input.source === "in_app" && input.durationMs > IN_APP_MAX_DURATION_MS) {
    issues.push({ field: "durationMs", issue: "in_app_max_8_min" });
  }
  if (input.source === "import" && input.durationMs > IMPORT_MAX_DURATION_MS) {
    issues.push({ field: "durationMs", issue: "import_max_1_hour" });
  }
  if (input.byteSize > IMPORT_MAX_BYTES) {
    issues.push({ field: "byteSize", issue: "import_max_8_gb" });
  }
  return issues;
}

export function partCountFor(byteSize: number, partSize = MULTIPART_PART_SIZE_BYTES): number {
  return Math.max(1, Math.ceil(byteSize / partSize));
}

export function isBusinessRuleViolation(issues: LimitViolation[]): boolean {
  return issues.some((issue) =>
    issue.issue === "in_app_max_8_min" ||
    issue.issue === "import_max_1_hour" ||
    issue.issue === "import_max_8_gb",
  );
}
