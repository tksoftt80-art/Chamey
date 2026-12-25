import type { CloudFormationCustomResourceEvent } from "aws-lambda";
import { STAGE2_MIGRATION_ID, STAGE2_MIGRATION_SQL, countryPolicySeedSql } from "../db/sql.js";
import { withClient } from "../db/pool.js";

async function applyMigrations(): Promise<void> {
  await withClient(async (client) => {
    await client.query(STAGE2_MIGRATION_SQL);
    await client.query(countryPolicySeedSql());
    await client.query(`INSERT INTO schema_migrations (id) VALUES ($1) ON CONFLICT (id) DO NOTHING`, [
      STAGE2_MIGRATION_ID,
    ]);
  });
}

export async function handler(event: CloudFormationCustomResourceEvent): Promise<{
  PhysicalResourceId: string;
  Data?: Record<string, string>;
}> {
  const physicalResourceId = "chamey-test-stage2-schema";
  if (event.RequestType === "Delete") {
    return { PhysicalResourceId: physicalResourceId };
  }
  await applyMigrations();
  return {
    PhysicalResourceId: physicalResourceId,
    Data: { migrationId: STAGE2_MIGRATION_ID },
  };
}
