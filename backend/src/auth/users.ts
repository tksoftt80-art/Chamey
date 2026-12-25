import { createHash } from "node:crypto";
import type pg from "pg";
import type { AgeBand } from "./age.js";

export type CountryPolicy = {
  countryCode: string;
  appAccess: "allowed" | "restricted" | "blocked";
  minAppAge: number;
  privacyRegime: string;
};

export type StoredUser = {
  id: string;
  cognitoSub: string;
  email: string;
  emailVerifiedAt: Date | null;
  status: string;
  locale: string;
  birthDate: string;
  ageBand: AgeBand;
  declaredCountry: string;
  policyCountry: string;
  privacyRegime: string;
  firstName: string;
  lastName: string;
  username: string;
  displayName: string;
};

export function hashToken(token: string): string {
  return createHash("sha256").update(token).digest("hex");
}

export async function getCountryPolicy(
  client: pg.PoolClient,
  countryCode: string,
): Promise<CountryPolicy> {
  const existing = await client.query<{
    country_code: string;
    app_access: CountryPolicy["appAccess"];
    min_app_age: number;
    privacy_regime: string;
  }>(
    `SELECT country_code, app_access, min_app_age, privacy_regime
     FROM country_policies WHERE country_code = $1`,
    [countryCode],
  );
  const row = existing.rows[0];
  if (row) {
    return {
      countryCode: row.country_code.trim(),
      appAccess: row.app_access,
      minAppAge: row.min_app_age,
      privacyRegime: row.privacy_regime,
    };
  }

  await client.query(
    `INSERT INTO country_policies (
       country_code, app_access, min_app_age, privacy_regime
     ) VALUES ($1, 'allowed', 16, 'ROW_DEFAULT')
     ON CONFLICT (country_code) DO NOTHING`,
    [countryCode],
  );

  return {
    countryCode,
    appAccess: "allowed",
    minAppAge: 16,
    privacyRegime: "ROW_DEFAULT",
  };
}

export async function findUserByEmail(client: pg.PoolClient, email: string): Promise<StoredUser | null> {
  return findUser(client, "u.email = $1", [email]);
}

export async function findUserByUsername(
  client: pg.PoolClient,
  username: string,
): Promise<StoredUser | null> {
  return findUser(client, "p.username = $1", [username]);
}

export async function findUserBySub(client: pg.PoolClient, sub: string): Promise<StoredUser | null> {
  return findUser(client, "u.cognito_sub = $1", [sub]);
}

export async function findUserByLogin(client: pg.PoolClient, login: string): Promise<StoredUser | null> {
  if (login.includes("@")) {
    return findUserByEmail(client, login.toLowerCase());
  }
  return findUserByUsername(client, login.toLowerCase());
}

async function findUser(
  client: pg.PoolClient,
  where: string,
  params: unknown[],
): Promise<StoredUser | null> {
  const result = await client.query<{
    id: string;
    cognito_sub: string;
    email: string;
    email_verified_at: Date | null;
    status: string;
    locale: string;
    birth_date: string;
    age_band: AgeBand;
    declared_country: string;
    policy_country: string;
    privacy_regime: string;
    first_name: string;
    last_name: string;
    username: string;
    display_name: string;
  }>(
    `SELECT u.id, u.cognito_sub, u.email, u.email_verified_at, u.status, u.locale,
            u.birth_date::text, u.age_band, u.declared_country, u.policy_country, u.privacy_regime,
            p.first_name, p.last_name, p.username, p.display_name
     FROM users u
     JOIN profiles p ON p.user_id = u.id
     WHERE ${where}
     LIMIT 1`,
    params,
  );
  const row = result.rows[0];
  if (!row) {
    return null;
  }
  return {
    id: row.id,
    cognitoSub: row.cognito_sub,
    email: row.email,
    emailVerifiedAt: row.email_verified_at,
    status: row.status,
    locale: row.locale,
    birthDate: row.birth_date,
    ageBand: row.age_band,
    declaredCountry: row.declared_country.trim(),
    policyCountry: row.policy_country.trim(),
    privacyRegime: row.privacy_regime,
    firstName: row.first_name,
    lastName: row.last_name,
    username: row.username,
    displayName: row.display_name,
  };
}

export async function insertSignup(
  client: pg.PoolClient,
  input: {
    cognitoSub: string;
    email: string;
    firstName: string;
    lastName: string;
    username: string;
    birthDate: string;
    ageBand: AgeBand;
    declaredCountry: string;
    policyCountry: string;
    privacyRegime: string;
    locale: string;
    termsVersion: string;
    privacyVersion: string;
    marketingOptIn: boolean;
    ip: string | null;
    userAgent: string | null;
  },
): Promise<StoredUser> {
  await client.query("BEGIN");
  try {
    const userResult = await client.query<{ id: string }>(
      `INSERT INTO users (
         cognito_sub, email, status, locale, birth_date, age_band, declared_country,
         policy_country, privacy_regime, terms_version, privacy_version,
         terms_accepted_at, privacy_accepted_at
       ) VALUES ($1,$2,'pending_verification',$3,$4,$5,$6,$7,$8,$9,$10, now(), now())
       RETURNING id`,
      [
        input.cognitoSub,
        input.email,
        input.locale,
        input.birthDate,
        input.ageBand,
        input.declaredCountry,
        input.policyCountry,
        input.privacyRegime,
        input.termsVersion,
        input.privacyVersion,
      ],
    );
    const userId = userResult.rows[0]?.id;
    if (!userId) {
      throw new Error("Failed to insert user");
    }
    const displayName = `${input.firstName} ${input.lastName}`.trim();
    await client.query(
      `INSERT INTO profiles (user_id, username, display_name, first_name, last_name)
       VALUES ($1,$2,$3,$4,$5)`,
      [userId, input.username, displayName, input.firstName, input.lastName],
    );
    await client.query(
      `INSERT INTO user_legal_acceptances (user_id, doc_type, version, accepted_at)
       VALUES ($1, 'terms', $2, now()), ($1, 'privacy', $3, now())`,
      [userId, input.termsVersion, input.privacyVersion],
    );
    await client.query(
      `INSERT INTO consent_events (user_id, category, granted, policy_version, source, ip_inet, user_agent)
       VALUES
         ($1, 'necessary', true, $2, 'onboarding', $3, $4),
         ($1, 'marketing', $5, $2, 'onboarding', $3, $4)`,
      [userId, input.privacyVersion, input.ip, input.userAgent, input.marketingOptIn],
    );
    await client.query(
      `INSERT INTO minor_flags (user_id, age_band, restricted_dm, restricted_live, restricted_wallet)
       VALUES ($1, $2, $3, true, true)`,
      [userId, input.ageBand, input.ageBand === "teen"],
    );
    await client.query(
      `INSERT INTO auth_events (user_id, email_attempt, event_type, ip_inet, user_agent)
       VALUES ($1, $2, 'signup', $3, $4)`,
      [userId, input.email, input.ip, input.userAgent],
    );
    await client.query("COMMIT");
    const stored = await findUserBySub(client, input.cognitoSub);
    if (!stored) {
      throw new Error("Signup persisted but user could not be reloaded");
    }
    return stored;
  } catch (error) {
    await client.query("ROLLBACK");
    throw error;
  }
}

export async function markEmailVerified(client: pg.PoolClient, userId: string): Promise<void> {
  await client.query(
    `UPDATE users
     SET email_verified_at = COALESCE(email_verified_at, now()),
         status = CASE WHEN status = 'pending_verification' THEN 'active' ELSE status END,
         updated_at = now()
     WHERE id = $1`,
    [userId],
  );
  await client.query(
    `INSERT INTO auth_events (user_id, event_type) VALUES ($1, 'email_verified')`,
    [userId],
  );
}

export async function recordLogin(
  client: pg.PoolClient,
  userId: string,
  refreshToken: string,
  ip: string | null,
  userAgent: string | null,
): Promise<void> {
  await client.query(
    `UPDATE users SET last_login_at = now(), updated_at = now() WHERE id = $1`,
    [userId],
  );
  await client.query(
    `INSERT INTO user_sessions (user_id, refresh_token_hash, ip_inet, user_agent, expires_at)
     VALUES ($1, $2, $3, $4, now() + interval '30 days')`,
    [userId, hashToken(refreshToken), ip, userAgent],
  );
  await client.query(
    `INSERT INTO auth_events (user_id, event_type, ip_inet, user_agent)
     VALUES ($1, 'login_success', $2, $3)`,
    [userId, ip, userAgent],
  );
}

export async function recordLoginFailure(
  client: pg.PoolClient,
  email: string | null,
  ip: string | null,
  userAgent: string | null,
): Promise<void> {
  await client.query(
    `INSERT INTO auth_events (email_attempt, event_type, ip_inet, user_agent)
     VALUES ($1, 'login_failure', $2, $3)`,
    [email, ip, userAgent],
  );
}

export async function revokeSessions(
  client: pg.PoolClient,
  userId: string,
  reason: string,
): Promise<void> {
  await client.query(
    `UPDATE user_sessions
     SET revoked_at = now(), revoke_reason = $2
     WHERE user_id = $1 AND revoked_at IS NULL`,
    [userId, reason],
  );
}

export async function recordLogout(
  client: pg.PoolClient,
  userId: string,
  ip: string | null,
  userAgent: string | null,
): Promise<void> {
  await revokeSessions(client, userId, "logout");
  await client.query(
    `INSERT INTO auth_events (user_id, event_type, ip_inet, user_agent)
     VALUES ($1, 'logout', $2, $3)`,
    [userId, ip, userAgent],
  );
}

export async function recordPasswordReset(client: pg.PoolClient, userId: string): Promise<void> {
  await client.query(
    `UPDATE users SET password_changed_at = now(), updated_at = now() WHERE id = $1`,
    [userId],
  );
  await revokeSessions(client, userId, "password_reset");
  await client.query(
    `INSERT INTO auth_events (user_id, event_type) VALUES ($1, 'password_reset')`,
    [userId],
  );
}

export function publicUser(user: StoredUser) {
  return {
    id: user.id,
    email: user.email,
    emailVerified: Boolean(user.emailVerifiedAt),
    username: user.username,
    firstName: user.firstName,
    lastName: user.lastName,
    displayName: user.displayName,
    birthDate: user.birthDate,
    ageBand: user.ageBand,
    declaredCountry: user.declaredCountry,
    policyCountry: user.policyCountry,
    locale: user.locale,
    status: user.status,
    isMinor: user.ageBand === "teen",
  };
}
