import { createSign } from "node:crypto";

function requiredEnv(name: string): string {
  const value = process.env[name];
  if (!value || value.trim() === "") {
    throw new Error(`Missing required environment variable ${name}`);
  }
  return value;
}

export function cloudFrontBaseUrl(): string {
  return requiredEnv("CHAMEY_CLOUDFRONT_URL").replace(/\/+$/, "");
}

export function publicMediaUrl(path: string): string {
  const normalized = path.startsWith("/") ? path : `/${path}`;
  return `${cloudFrontBaseUrl()}${normalized}`;
}

function cloudFrontSafeBase64(input: Buffer): string {
  return input
    .toString("base64")
    .replace(/\+/g, "-")
    .replace(/=/g, "_")
    .replace(/\//g, "~");
}

export function signCloudFrontUrl(path: string, expiresAtEpochSeconds: number): string {
  const url = publicMediaUrl(path);
  const keyPairId = requiredEnv("CHAMEY_CLOUDFRONT_KEY_PAIR_ID");
  const privateKey = requiredEnv("CHAMEY_CLOUDFRONT_PRIVATE_KEY").replace(/\\n/g, "\n");
  const policy = JSON.stringify({
    Statement: [
      {
        Resource: url,
        Condition: {
          DateLessThan: { "AWS:EpochTime": expiresAtEpochSeconds },
        },
      },
    ],
  });
  const signer = createSign("RSA-SHA1");
  signer.update(policy);
  const signature = cloudFrontSafeBase64(signer.sign(privateKey));
  const separator = url.includes("?") ? "&" : "?";
  return `${url}${separator}Expires=${expiresAtEpochSeconds}&Signature=${signature}&Key-Pair-Id=${encodeURIComponent(keyPairId)}`;
}
