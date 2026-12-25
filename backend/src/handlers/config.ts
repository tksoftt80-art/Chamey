import type { APIGatewayProxyEvent, APIGatewayProxyResult } from "aws-lambda";
import { loadRemoteConfig } from "../config/remote-config.js";
import { failure, localeFrom, requestIdFrom, success } from "../http/envelope.js";

export async function handler(
  event: APIGatewayProxyEvent,
): Promise<APIGatewayProxyResult> {
  const requestId = requestIdFrom(event);
  const locale = localeFrom(event);

  try {
    return success(loadRemoteConfig(), requestId);
  } catch (error) {
    console.error("config_load_failed", {
      requestId,
      reason: error instanceof Error ? error.message : "unknown",
    });
    return failure("UNAVAILABLE", requestId, locale);
  }
}
