import type { APIGatewayProxyEvent, APIGatewayProxyResult } from "aws-lambda";
import { failure, localeFrom, requestIdFrom, success } from "../http/envelope.js";
import { MEDIA_MESSAGES, MediaFailure } from "../media/errors.js";
import {
  abortUpload,
  completeUpload,
  downloadVideo,
  favorite,
  getSoundForViewer,
  getUpload,
  getVideoForViewer,
  initUpload,
  listFavorites,
  listMine,
  listUploadParts,
  listVideosForSound,
  patchCaptions,
  requestUploadParts,
  unfavorite,
} from "../media/service.js";

function json(statusCode: number, body: unknown, requestId: string): APIGatewayProxyResult {
  return {
    statusCode,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "x-request-id": requestId,
      "cache-control": "no-store",
    },
    body: JSON.stringify(body),
  };
}

function mediaFailure(error: unknown, requestId: string, locale: "en" | "ro"): APIGatewayProxyResult {
  const failureError = error instanceof MediaFailure ? error : new MediaFailure("INTERNAL");
  const result = failure(failureError.code, requestId, locale, failureError.details);
  if (failureError.messageKey) {
    const parsed = JSON.parse(result.body) as { error: { message: string } };
    parsed.error.message = MEDIA_MESSAGES[locale][failureError.messageKey] ?? parsed.error.message;
    result.body = JSON.stringify(parsed);
  }
  if (failureError.code === "RATE_LIMITED") {
    result.headers = { ...result.headers, "retry-after": "3600" };
  }
  return result;
}

function normalizePath(path: string): string {
  return path.replace(/^\/v1/, "").replace(/\/+$/, "") || "/";
}

export async function handler(event: APIGatewayProxyEvent): Promise<APIGatewayProxyResult> {
  const requestId = requestIdFrom(event);
  const locale = localeFrom(event);
  const method = event.httpMethod.toUpperCase();
  const path = normalizePath(event.path);

  try {
    if (method === "POST" && (path === "/uploads/init" || path === "/uploads")) {
      return success(await initUpload(event), requestId, 201);
    }
    const uploadMatch = path.match(/^\/uploads\/([^/]+)(?:\/(parts|complete|abort))?$/);
    if (uploadMatch) {
      const uploadId = uploadMatch[1] ?? "";
      const action = uploadMatch[2];
      if (method === "GET" && !action) {
        return success(await getUpload(event, uploadId), requestId);
      }
      if (method === "GET" && action === "parts") {
        return success(await listUploadParts(event, uploadId), requestId);
      }
      if (method === "POST" && action === "parts") {
        return success(await requestUploadParts(event, uploadId), requestId);
      }
      if (method === "POST" && action === "complete") {
        return success(await completeUpload(event, uploadId), requestId);
      }
      if (method === "POST" && action === "abort") {
        return success(await abortUpload(event, uploadId), requestId);
      }
    }
    if (method === "GET" && path === "/me/videos") {
      const listed = await listMine(event);
      return json(200, { data: listed.data, page: listed.page, notifications: listed.notifications, meta: { requestId } }, requestId);
    }
    if (method === "GET" && path === "/me/sounds/favorites") {
      const listed = await listFavorites(event);
      return json(200, { data: listed.data, page: listed.page, meta: { requestId } }, requestId);
    }
    const videoMatch = path.match(/^\/videos\/([^/]+)(?:\/(captions|download))?$/);
    if (videoMatch) {
      const videoId = videoMatch[1] ?? "";
      const action = videoMatch[2];
      if (method === "GET" && !action) {
        return success(await getVideoForViewer(event, videoId), requestId);
      }
      if ((method === "PATCH" || method === "POST") && action === "captions") {
        return success(await patchCaptions(event, videoId), requestId);
      }
      if ((method === "GET" || method === "POST") && action === "download") {
        return success(await downloadVideo(event, videoId), requestId);
      }
    }
    const soundMatch = path.match(/^\/sounds\/([^/]+)(?:\/(favorite|videos))?$/);
    if (soundMatch) {
      const soundId = soundMatch[1] ?? "";
      const action = soundMatch[2];
      if (method === "GET" && !action) {
        return success(await getSoundForViewer(event, soundId), requestId);
      }
      if (method === "GET" && action === "videos") {
        const listed = await listVideosForSound(event, soundId);
        return json(200, { data: listed.data, page: listed.page, meta: { requestId } }, requestId);
      }
      if (method === "POST" && action === "favorite") {
        return success(await favorite(event, soundId), requestId);
      }
      if (method === "DELETE" && action === "favorite") {
        return success(await unfavorite(event, soundId), requestId);
      }
    }
    return failure("NOT_FOUND", requestId, locale);
  } catch (error) {
    console.error("media_handler_failed", {
      requestId,
      route: `${method} ${path}`,
      reason: error instanceof Error ? error.name : "unknown",
    });
    return mediaFailure(error, requestId, locale);
  }
}
