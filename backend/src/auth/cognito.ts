import {
  AdminDeleteUserCommand,
  AdminUserGlobalSignOutCommand,
  CognitoIdentityProviderClient,
  ConfirmForgotPasswordCommand,
  ConfirmSignUpCommand,
  ForgotPasswordCommand,
  GlobalSignOutCommand,
  InitiateAuthCommand,
  ResendConfirmationCodeCommand,
  SignUpCommand,
  type InitiateAuthCommandOutput,
} from "@aws-sdk/client-cognito-identity-provider";

export type CognitoTokens = {
  accessToken: string;
  idToken: string;
  refreshToken: string;
  expiresIn: number;
};

export type CognitoPort = {
  signUp(input: {
    username: string;
    email: string;
    password: string;
    firstName: string;
    lastName: string;
  }): Promise<{ sub: string; userConfirmed: boolean }>;
  confirmSignUp(username: string, code: string): Promise<void>;
  resendConfirmation(username: string): Promise<void>;
  initiatePasswordAuth(username: string, password: string): Promise<CognitoTokens>;
  refresh(refreshToken: string): Promise<Omit<CognitoTokens, "refreshToken"> & { refreshToken?: string }>;
  globalSignOut(accessToken: string): Promise<void>;
  forgotPassword(username: string): Promise<void>;
  confirmForgotPassword(username: string, code: string, newPassword: string): Promise<void>;
  adminGlobalSignOut(username: string): Promise<void>;
  adminDeleteUser(username: string): Promise<void>;
};

function requiredEnv(name: string): string {
  const value = process.env[name];
  if (!value || value.trim() === "") {
    throw new Error(`Missing required environment variable ${name}`);
  }
  return value;
}

function tokensFrom(result: InitiateAuthCommandOutput, fallbackRefresh?: string): CognitoTokens {
  const auth = result.AuthenticationResult;
  if (!auth?.AccessToken || !auth.IdToken || !(auth.RefreshToken ?? fallbackRefresh)) {
    throw Object.assign(new Error("Cognito did not return tokens"), { name: "NotAuthorizedException" });
  }
  return {
    accessToken: auth.AccessToken,
    idToken: auth.IdToken,
    refreshToken: auth.RefreshToken ?? fallbackRefresh ?? "",
    expiresIn: auth.ExpiresIn ?? 3600,
  };
}

export function createCognitoPort(): CognitoPort {
  const client = new CognitoIdentityProviderClient({});
  const clientId = requiredEnv("COGNITO_CLIENT_ID");
  const userPoolId = requiredEnv("COGNITO_USER_POOL_ID");

  return {
    async signUp(input) {
      const result = await client.send(
        new SignUpCommand({
          ClientId: clientId,
          Username: input.username,
          Password: input.password,
          UserAttributes: [{ Name: "email", Value: input.email }],
        }),
      );
      if (!result.UserSub) {
        throw new Error("Cognito signup did not return a subject");
      }
      return { sub: result.UserSub, userConfirmed: result.UserConfirmed === true };
    },
    async confirmSignUp(username, code) {
      await client.send(
        new ConfirmSignUpCommand({
          ClientId: clientId,
          Username: username,
          ConfirmationCode: code,
        }),
      );
    },
    async resendConfirmation(username) {
      await client.send(
        new ResendConfirmationCodeCommand({
          ClientId: clientId,
          Username: username,
        }),
      );
    },
    async initiatePasswordAuth(username, password) {
      const result = await client.send(
        new InitiateAuthCommand({
          ClientId: clientId,
          AuthFlow: "USER_PASSWORD_AUTH",
          AuthParameters: {
            USERNAME: username,
            PASSWORD: password,
          },
        }),
      );
      return tokensFrom(result);
    },
    async refresh(refreshToken) {
      const result = await client.send(
        new InitiateAuthCommand({
          ClientId: clientId,
          AuthFlow: "REFRESH_TOKEN_AUTH",
          AuthParameters: {
            REFRESH_TOKEN: refreshToken,
          },
        }),
      );
      const tokens = tokensFrom(result, refreshToken);
      return {
        accessToken: tokens.accessToken,
        idToken: tokens.idToken,
        expiresIn: tokens.expiresIn,
        ...(result.AuthenticationResult?.RefreshToken
          ? { refreshToken: result.AuthenticationResult.RefreshToken }
          : {}),
      };
    },
    async globalSignOut(accessToken) {
      await client.send(new GlobalSignOutCommand({ AccessToken: accessToken }));
    },
    async forgotPassword(username) {
      await client.send(
        new ForgotPasswordCommand({
          ClientId: clientId,
          Username: username,
        }),
      );
    },
    async confirmForgotPassword(username, code, newPassword) {
      await client.send(
        new ConfirmForgotPasswordCommand({
          ClientId: clientId,
          Username: username,
          ConfirmationCode: code,
          Password: newPassword,
        }),
      );
    },
    async adminGlobalSignOut(username) {
      await client.send(
        new AdminUserGlobalSignOutCommand({
          UserPoolId: userPoolId,
          Username: username,
        }),
      );
    },
    async adminDeleteUser(username) {
      await client.send(
        new AdminDeleteUserCommand({
          UserPoolId: userPoolId,
          Username: username,
        }),
      );
    },
  };
}

export function cognitoErrorName(error: unknown): string {
  if (error && typeof error === "object" && "name" in error && typeof error.name === "string") {
    return error.name;
  }
  return "UnknownError";
}

export function cognitoErrorMessage(error: unknown): string {
  if (error && typeof error === "object" && "message" in error && typeof error.message === "string") {
    return error.message;
  }
  return "";
}

export function safeCognitoMessage(message: string): string {
  return message
    .replace(/[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/gi, "[redacted-email]")
    .replace(/\b\d{6}\b/g, "[redacted-code]")
    .slice(0, 240);
}
