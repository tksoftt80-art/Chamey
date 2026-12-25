import type { AgeBand } from "./age.js";
import { withClient } from "../db/pool.js";
import {
  findUserByEmail,
  findUserByLogin,
  findUserBySub,
  getCountryPolicy,
  insertSignup,
  markEmailVerified,
  recordLogin,
  recordLoginFailure,
  recordLogout,
  recordPasswordReset,
  type CountryPolicy,
  type StoredUser,
} from "./users.js";

export type SignupRecord = {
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
};

export type UserStore = {
  getCountryPolicy(countryCode: string): Promise<CountryPolicy>;
  findUserByEmail(email: string): Promise<StoredUser | null>;
  findUserByLogin(login: string): Promise<StoredUser | null>;
  findUserBySub(sub: string): Promise<StoredUser | null>;
  insertSignup(input: SignupRecord): Promise<StoredUser>;
  markEmailVerified(userId: string): Promise<void>;
  recordLogin(userId: string, refreshToken: string, ip: string | null, userAgent: string | null): Promise<void>;
  recordLoginFailure(email: string | null, ip: string | null, userAgent: string | null): Promise<void>;
  recordLogout(userId: string, ip: string | null, userAgent: string | null): Promise<void>;
  recordPasswordReset(userId: string): Promise<void>;
};

export function createPgStore(): UserStore {
  return {
    getCountryPolicy: (countryCode) => withClient((client) => getCountryPolicy(client, countryCode)),
    findUserByEmail: (email) => withClient((client) => findUserByEmail(client, email)),
    findUserByLogin: (login) => withClient((client) => findUserByLogin(client, login)),
    findUserBySub: (sub) => withClient((client) => findUserBySub(client, sub)),
    insertSignup: (input) => withClient((client) => insertSignup(client, input)),
    markEmailVerified: (userId) => withClient((client) => markEmailVerified(client, userId)),
    recordLogin: (userId, refreshToken, ip, userAgent) =>
      withClient((client) => recordLogin(client, userId, refreshToken, ip, userAgent)),
    recordLoginFailure: (email, ip, userAgent) =>
      withClient((client) => recordLoginFailure(client, email, ip, userAgent)),
    recordLogout: (userId, ip, userAgent) => withClient((client) => recordLogout(client, userId, ip, userAgent)),
    recordPasswordReset: (userId) => withClient((client) => recordPasswordReset(client, userId)),
  };
}
