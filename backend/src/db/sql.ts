export const STAGE2_MIGRATION_ID = "002_stage2_identity";

export const STAGE2_MIGRATION_SQL = `
CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS citext;
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE IF NOT EXISTS schema_migrations (
  id text PRIMARY KEY,
  applied_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS country_policies (
  country_code char(2) PRIMARY KEY,
  app_access text NOT NULL CHECK (app_access IN ('allowed', 'restricted', 'blocked')),
  min_app_age integer NOT NULL CHECK (min_app_age >= 16),
  min_wallet_age integer NOT NULL DEFAULT 18,
  min_payout_age integer NOT NULL DEFAULT 18,
  min_live_host_age integer NOT NULL DEFAULT 18,
  privacy_regime text NOT NULL,
  wallet_availability text NOT NULL DEFAULT 'waitlist',
  payout_availability text NOT NULL DEFAULT 'waitlist',
  kyc_required_for_payout boolean NOT NULL DEFAULT true,
  version text NOT NULL DEFAULT '2026-12-01',
  effective_from timestamptz NOT NULL DEFAULT now(),
  effective_to timestamptz NULL
);

CREATE TABLE IF NOT EXISTS users (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  cognito_sub text UNIQUE NOT NULL,
  email citext UNIQUE NOT NULL,
  email_verified_at timestamptz NULL,
  phone_e164 text UNIQUE NULL,
  phone_verified_at timestamptz NULL,
  mfa_enabled boolean NOT NULL DEFAULT false,
  allow_sound_reuse boolean NOT NULL DEFAULT true,
  withdraw_pin_hash text NULL,
  withdraw_pin_failed_count integer NOT NULL DEFAULT 0,
  withdraw_pin_locked_until timestamptz NULL,
  follower_transfer_last_started_at timestamptz NULL,
  password_changed_at timestamptz NULL,
  status text NOT NULL CHECK (status IN ('pending_verification','active','deactivated','pending_deletion','deleted','banned')),
  role text NOT NULL DEFAULT 'user' CHECK (role IN ('user','moderator','admin')),
  locale text NOT NULL DEFAULT 'en',
  timezone text NOT NULL DEFAULT 'UTC',
  birth_date date NOT NULL,
  age_band text NOT NULL CHECK (age_band IN ('teen','adult')),
  declared_country char(2) NOT NULL,
  play_country char(2) NULL,
  last_seen_country char(2) NULL,
  policy_country char(2) NOT NULL REFERENCES country_policies(country_code),
  privacy_regime text NOT NULL,
  terms_version text NOT NULL,
  privacy_version text NOT NULL,
  terms_accepted_at timestamptz NOT NULL,
  privacy_accepted_at timestamptz NOT NULL,
  last_login_at timestamptz NULL,
  deletion_requested_at timestamptz NULL,
  deletion_scheduled_at timestamptz NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS users_status_idx ON users (status);
CREATE INDEX IF NOT EXISTS users_created_at_idx ON users (created_at);

CREATE TABLE IF NOT EXISTS profiles (
  user_id uuid PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  username citext UNIQUE NOT NULL,
  username_changed_at timestamptz NULL,
  display_name text NOT NULL,
  first_name text NOT NULL,
  last_name text NOT NULL,
  bio varchar(160) NOT NULL DEFAULT '',
  website_url text NULL,
  avatar_asset_id uuid NULL,
  is_private boolean NOT NULL DEFAULT false,
  is_verified_badge boolean NOT NULL DEFAULT false,
  follower_count integer NOT NULL DEFAULT 0 CHECK (follower_count >= 0),
  following_count integer NOT NULL DEFAULT 0 CHECK (following_count >= 0),
  like_count bigint NOT NULL DEFAULT 0 CHECK (like_count >= 0),
  video_count integer NOT NULL DEFAULT 0 CHECK (video_count >= 0),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS profiles_username_trgm ON profiles USING gin (username gin_trgm_ops);
CREATE INDEX IF NOT EXISTS profiles_display_name_trgm ON profiles USING gin (display_name gin_trgm_ops);

CREATE TABLE IF NOT EXISTS user_sessions (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  refresh_token_hash text NOT NULL,
  device_id uuid NULL,
  ip_inet inet NULL,
  user_agent text NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  last_seen_at timestamptz NOT NULL DEFAULT now(),
  expires_at timestamptz NOT NULL,
  revoked_at timestamptz NULL,
  revoke_reason text NULL
);

CREATE INDEX IF NOT EXISTS user_sessions_user_revoked_idx ON user_sessions (user_id, revoked_at);
CREATE INDEX IF NOT EXISTS user_sessions_expires_idx ON user_sessions (expires_at);

CREATE TABLE IF NOT EXISTS auth_events (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NULL REFERENCES users(id) ON DELETE SET NULL,
  email_attempt citext NULL,
  event_type text NOT NULL CHECK (event_type IN ('login_success','login_failure','logout','password_reset','email_changed','mfa_challenge','signup','email_verified')),
  ip_inet inet NULL,
  user_agent text NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS auth_events_created_idx ON auth_events (created_at);

CREATE TABLE IF NOT EXISTS consent_events (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NULL REFERENCES users(id) ON DELETE RESTRICT,
  anonymous_id uuid NULL,
  category text NOT NULL CHECK (category IN ('necessary','functional','analytics','personalization','marketing')),
  granted boolean NOT NULL,
  policy_version text NOT NULL,
  source text NOT NULL CHECK (source IN ('banner','onboarding','settings','migration')),
  ip_inet inet NULL,
  user_agent text NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS consent_events_user_created_idx ON consent_events (user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS user_legal_acceptances (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  doc_type text NOT NULL CHECK (doc_type IN ('terms','privacy')),
  version text NOT NULL,
  accepted_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (user_id, doc_type, version)
);

CREATE TABLE IF NOT EXISTS minor_flags (
  user_id uuid PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  age_band text NOT NULL CHECK (age_band IN ('teen','adult')),
  guardian_email text NULL,
  restricted_dm boolean NOT NULL DEFAULT false,
  restricted_live boolean NOT NULL DEFAULT true,
  restricted_wallet boolean NOT NULL DEFAULT true,
  updated_at timestamptz NOT NULL DEFAULT now()
);
`;

const GDPR_EU = ["RO","DE","FR","IT","ES","NL","IE","PL","AT","BE","PT","SE","DK","FI","GR","HU","CZ","BG","HR","CY","EE","LV","LT","LU","MT","SK","SI"];
const UK = ["GB"];
const US = ["US"];
const BR = ["BR"];
const CA = ["CA"];
const JP = ["JP"];
const BLOCKED = ["KP", "IR", "SY", "CU"];

function policyRow(
  code: string,
  regime: string,
  access: "allowed" | "blocked",
): string {
  return `('${code}', '${access}', 16, 18, 18, 18, '${regime}', 'waitlist', 'waitlist', true, '2026-12-01')`;
}

export function countryPolicySeedSql(): string {
  const rows: string[] = [];
  for (const code of GDPR_EU) rows.push(policyRow(code, "GDPR_EU", "allowed"));
  for (const code of UK) rows.push(policyRow(code, "UK_GDPR", "allowed"));
  for (const code of US) rows.push(policyRow(code, "US_STATE", "allowed"));
  for (const code of BR) rows.push(policyRow(code, "LGPD", "allowed"));
  for (const code of CA) rows.push(policyRow(code, "PIPEDA", "allowed"));
  for (const code of JP) rows.push(policyRow(code, "APPI", "allowed"));
  for (const code of BLOCKED) rows.push(policyRow(code, "ROW_DEFAULT", "blocked"));
  rows.push(policyRow("ZZ", "ROW_DEFAULT", "allowed"));
  return `
INSERT INTO country_policies (
  country_code, app_access, min_app_age, min_wallet_age, min_payout_age, min_live_host_age,
  privacy_regime, wallet_availability, payout_availability, kyc_required_for_payout, version
) VALUES
${rows.join(",\n")}
ON CONFLICT (country_code) DO NOTHING;
`;
}
