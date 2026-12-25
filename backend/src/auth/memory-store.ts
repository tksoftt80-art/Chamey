import { randomUUID } from "node:crypto";
import type { CountryPolicy, StoredUser } from "./users.js";
import type { SignupRecord, UserStore } from "./store.js";

const BLOCKED = new Set(["KP", "IR", "SY", "CU"]);

export function createMemoryStore(): UserStore & { users: StoredUser[] } {
  const users: StoredUser[] = [];
  const policies = new Map<string, CountryPolicy>();

  return {
    users,
    async getCountryPolicy(countryCode) {
      const existing = policies.get(countryCode);
      if (existing) {
        return existing;
      }
      const policy: CountryPolicy = {
        countryCode,
        appAccess: BLOCKED.has(countryCode) ? "blocked" : "allowed",
        minAppAge: 16,
        privacyRegime: countryCode === "RO" ? "GDPR_EU" : "ROW_DEFAULT",
      };
      policies.set(countryCode, policy);
      return policy;
    },
    async findUserByEmail(email) {
      return users.find((user) => user.email === email) ?? null;
    },
    async findUserByLogin(login) {
      const normalized = login.toLowerCase();
      return users.find((user) => user.email === normalized || user.username === normalized) ?? null;
    },
    async findUserBySub(sub) {
      return users.find((user) => user.cognitoSub === sub) ?? null;
    },
    async insertSignup(input: SignupRecord) {
      if (users.some((user) => user.email === input.email)) {
        throw new Error("email taken");
      }
      if (users.some((user) => user.username === input.username)) {
        throw new Error("username taken");
      }
      const stored: StoredUser = {
        id: randomUUID(),
        cognitoSub: input.cognitoSub,
        email: input.email,
        emailVerifiedAt: null,
        status: "pending_verification",
        locale: input.locale,
        birthDate: input.birthDate,
        ageBand: input.ageBand,
        declaredCountry: input.declaredCountry,
        policyCountry: input.policyCountry,
        privacyRegime: input.privacyRegime,
        firstName: input.firstName,
        lastName: input.lastName,
        username: input.username,
        displayName: `${input.firstName} ${input.lastName}`,
      };
      users.push(stored);
      return stored;
    },
    async markEmailVerified(userId) {
      const user = users.find((item) => item.id === userId);
      if (user) {
        user.emailVerifiedAt = new Date();
        user.status = "active";
      }
    },
    async recordLogin() {},
    async recordLoginFailure() {},
    async recordLogout() {},
    async recordPasswordReset() {},
  };
}
