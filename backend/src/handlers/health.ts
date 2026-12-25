import type { APIGatewayProxyEvent, APIGatewayProxyResult } from "aws-lambda";
import { localeFrom, requestIdFrom, success, failure } from "../http/envelope.js";

export async function handler(
  event: APIGatewayProxyEvent,
): Promise<APIGatewayProxyResult> {
  const requestId = requestIdFrom(event);
  const locale = localeFrom(event);

  try {
    return success(
      {
        status: "ok",
      },
      requestId,
    );
  } catch {
    return failure("INTERNAL", requestId, locale);
  }
}
