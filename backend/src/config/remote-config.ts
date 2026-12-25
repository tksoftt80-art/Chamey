export const APPLICATION_ID = "app.chamey.android";

export type RemoteConfig = {
  minAppVersion: string;
  applicationId: typeof APPLICATION_ID;
  locales: {
    enabled: Array<"en" | "ro">;
    fallback: "en";
  };
  upload: {
    inAppMaxDurationMs: number;
    importMaxDurationMs: number;
    importMaxBytes: number;
    multipartThresholdBytes: number;
  };
  gifts: {
    confirmationThresholdCoins: number;
  };
  featureFlags: {
    accounts: boolean;
    feed: boolean;
    upload: boolean;
    live: boolean;
    wallet: boolean;
    maintenance: boolean;
  };
  legal: {
    termsVersion: string;
    privacyVersion: string;
  };
  auth: {
    minAppAge: number;
    passwordMinLength: number;
  };
};

function requiredEnv(name: string): string {
  const value = process.env[name];
  if (!value || value.trim() === "") {
    throw new Error(`Missing required environment variable ${name}`);
  }
  return value;
}

function requiredInt(name: string): number {
  const raw = requiredEnv(name);
  const parsed = Number.parseInt(raw, 10);
  if (!Number.isFinite(parsed)) {
    throw new Error(`Environment variable ${name} must be an integer`);
  }
  return parsed;
}

function requiredBool(name: string): boolean {
  const raw = requiredEnv(name).toLowerCase();
  if (raw === "true") {
    return true;
  }
  if (raw === "false") {
    return false;
  }
  throw new Error(`Environment variable ${name} must be true or false`);
}

export function loadRemoteConfig(): RemoteConfig {
  const locales = requiredEnv("CHAMEY_LOCALES")
    .split(",")
    .map((item) => item.trim())
    .filter((item): item is "en" | "ro" => item === "en" || item === "ro");

  if (locales.length === 0) {
    throw new Error("CHAMEY_LOCALES must include at least one supported locale");
  }

  return {
    minAppVersion: requiredEnv("CHAMEY_MIN_APP_VERSION"),
    applicationId: APPLICATION_ID,
    locales: {
      enabled: locales,
      fallback: "en",
    },
    upload: {
      inAppMaxDurationMs: requiredInt("CHAMEY_UPLOAD_IN_APP_MAX_DURATION_MS"),
      importMaxDurationMs: requiredInt("CHAMEY_UPLOAD_IMPORT_MAX_DURATION_MS"),
      importMaxBytes: requiredInt("CHAMEY_UPLOAD_IMPORT_MAX_BYTES"),
      multipartThresholdBytes: requiredInt("CHAMEY_UPLOAD_MULTIPART_THRESHOLD_BYTES"),
    },
    gifts: {
      confirmationThresholdCoins: requiredInt("CHAMEY_GIFT_CONFIRMATION_THRESHOLD_COINS"),
    },
    featureFlags: {
      accounts: requiredBool("CHAMEY_FEATURE_ACCOUNTS"),
      feed: requiredBool("CHAMEY_FEATURE_FEED"),
      upload: requiredBool("CHAMEY_FEATURE_UPLOAD"),
      live: requiredBool("CHAMEY_FEATURE_LIVE"),
      wallet: requiredBool("CHAMEY_FEATURE_WALLET"),
      maintenance: requiredBool("CHAMEY_FEATURE_MAINTENANCE"),
    },
    legal: {
      termsVersion: requiredEnv("CHAMEY_TERMS_VERSION"),
      privacyVersion: requiredEnv("CHAMEY_PRIVACY_VERSION"),
    },
    auth: {
      minAppAge: requiredInt("CHAMEY_MIN_APP_AGE"),
      passwordMinLength: requiredInt("CHAMEY_PASSWORD_MIN_LENGTH"),
    },
  };
}
