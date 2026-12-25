import { readFileSync } from "node:fs";
import { join } from "node:path";
import { GetSecretValueCommand, SecretsManagerClient } from "@aws-sdk/client-secrets-manager";
import pg from "pg";

type AuroraSecret = {
  username: string;
  password: string;
  host: string;
  port: number | string;
  dbname?: string;
  dbClusterIdentifier?: string;
};

let pool: pg.Pool | undefined;
let secretCache: AuroraSecret | undefined;

function requiredEnv(name: string): string {
  const value = process.env[name];
  if (!value || value.trim() === "") {
    throw new Error(`Missing required environment variable ${name}`);
  }
  return value;
}

function loadCaBundle(): string | undefined {
  const candidates = [
    process.env.CHAMEY_RDS_CA_PATH,
    "/var/task/rds-global-bundle.pem",
    join(process.cwd(), "certs/rds-global-bundle.pem"),
  ].filter((value): value is string => Boolean(value));

  for (const candidate of candidates) {
    try {
      return readFileSync(candidate, "utf8");
    } catch {
      // try next path
    }
  }
  return undefined;
}

async function loadSecret(): Promise<AuroraSecret> {
  if (secretCache) {
    return secretCache;
  }
  const client = new SecretsManagerClient({});
  const response = await client.send(
    new GetSecretValueCommand({ SecretId: requiredEnv("AURORA_SECRET_ARN") }),
  );
  if (!response.SecretString) {
    throw new Error("Aurora secret is empty");
  }
  secretCache = JSON.parse(response.SecretString) as AuroraSecret;
  return secretCache;
}

export async function getPool(): Promise<pg.Pool> {
  if (pool) {
    return pool;
  }
  const secret = await loadSecret();
  const ca = loadCaBundle();
  pool = new pg.Pool({
    host: secret.host,
    port: Number(secret.port),
    user: secret.username,
    password: secret.password,
    database: secret.dbname ?? "chamey",
    max: 2,
    idleTimeoutMillis: 10_000,
    connectionTimeoutMillis: 10_000,
    ssl: ca ? { rejectUnauthorized: true, ca } : { rejectUnauthorized: true },
  });
  return pool;
}

export async function withClient<T>(fn: (client: pg.PoolClient) => Promise<T>): Promise<T> {
  const db = await getPool();
  const client = await db.connect();
  try {
    return await fn(client);
  } finally {
    client.release();
  }
}
