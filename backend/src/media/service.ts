import { createHash, randomUUID } from "node:crypto";
import type { APIGatewayProxyEvent } from "aws-lambda";
import { headerValue } from "../http/locale.js";
import {
  abortMultipartUpload,
  completeMultipartUpload,
  createMultipartUpload,
  headRawObject,
  listUploadedParts,
  processedBucket,
  presignUploadPart,
  rawBucket,
} from "./aws.js";
import { publicMediaUrl, signCloudFrontUrl } from "./cdn.js";
import { MediaFailure } from "./errors.js";
import {
  IMPORT_MAX_BYTES,
  MULTIPART_PART_SIZE_BYTES,
  UPLOAD_INIT_HOURLY_LIMIT,
  UPLOAD_SESSION_TTL_MS,
  isBusinessRuleViolation,
  partCountFor,
  validateUploadLimits,
  type UploadInitInput,
  type UploadSource,
} from "./limits.js";
import { startProcessingPipeline } from "./pipeline.js";
import {
  countRecentUploads,
  favoriteSound,
  findUserBySub,
  getCaptionTrack,
  getSound,
  getUploadForUser,
  getVideo,
  insertUploadJob,
  insertUploadSession,
  isSoundFavorited,
  latestCopyrightCheck,
  listFavoriteSounds,
  listMyVideos,
  listPendingNotifications,
  listSoundVideos,
  listVideoAssets,
  markNotificationsDelivered,
  markUploadStatus,
  recordRateEvent,
  replaceCreatorCaptions,
  savePublishMetadata,
  setVideoState,
  soundAuthor,
  unfavoriteSound,
  upsertUploadedParts,
  type SoundRow,
  type VideoRow,
} from "./store.js";
import { serializeVtt } from "./vtt.js";
import { putProcessedObject } from "./aws.js";


function parseBody(event: APIGatewayProxyEvent): Record<string, unknown> {
  if (!event.body) {
    return {};
  }
  const raw = event.isBase64Encoded ? Buffer.from(event.body, "base64").toString("utf8") : event.body;
  try {
    const parsed = JSON.parse(raw) as unknown;
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
      throw new MediaFailure("VALIDATION_ERROR", [{ field: "body", issue: "object" }]);
    }
    return parsed as Record<string, unknown>;
  } catch (error) {
    if (error instanceof MediaFailure) {
      throw error;
    }
    throw new MediaFailure("VALIDATION_ERROR", [{ field: "body", issue: "json" }]);
  }
}

function asString(value: unknown): string {
  return typeof value === "string" ? value : "";
}

function asNumber(value: unknown): number {
  return typeof value === "number" ? value : Number(value);
}

export async function requireUser(event: APIGatewayProxyEvent) {
  const sub =
    (event.requestContext.authorizer?.claims?.sub as string | undefined) ??
    (event.requestContext.authorizer?.jwt?.claims?.sub as string | undefined);
  if (!sub) {
    throw new MediaFailure("UNAUTHENTICATED");
  }
  const user = await findUserBySub(sub);
  if (!user || user.status !== "active") {
    throw new MediaFailure("UNAUTHENTICATED");
  }
  return user;
}

function reuseBlock(sound: SoundRow): MediaFailure | null {
  if (sound.status === "copyright_blocked" || sound.copyright_state === "match" || sound.copyright_state === "blocked") {
    return new MediaFailure("BUSINESS_RULE", [{ field: "soundId", issue: "copyright_blocked" }], "sound_copyright_blocked");
  }
  if (sound.status === "blocked") {
    return new MediaFailure("BUSINESS_RULE", [{ field: "soundId", issue: "blocked" }], "sound_blocked");
  }
  if (!sound.reuse_allowed || sound.status === "reuse_disabled") {
    return new MediaFailure("BUSINESS_RULE", [{ field: "soundId", issue: "reuse_disabled" }], "sound_reuse_disabled");
  }
  return null;
}

async function presentVideo(video: VideoRow, viewerId: string | null) {
  const assets = await listVideoAssets(video.id);
  const byKind = Object.fromEntries(assets.map((asset) => [asset.kind, publicMediaUrl(asset.cloudfront_path)]));
  const captions = await getCaptionTrack(video.id);
  const sound = video.sound_id ? await getSound(video.sound_id) : null;
  const author = sound ? await soundAuthor(sound) : null;
  const copyright = await latestCopyrightCheck(video.id);
  return {
    id: video.id,
    status: video.status,
    caption: video.caption,
    durationMs: video.duration_ms,
    source: video.source,
    width: video.width,
    height: video.height,
    allowSoundReuse: video.allow_sound_reuse,
    allowDownload: video.allow_download,
    moderationState: video.moderation_state,
    failureCode: video.failure_code,
    publishedAt: video.published_at,
    playback: {
      hlsUrl: byKind.hls_master ?? null,
      dashUrl: byKind.dash_manifest ?? null,
      coverUrl: byKind.cover ?? null,
    },
    captions: captions
      ? {
          locale: captions.locale,
          source: captions.source,
          status: captions.status,
          vttUrl: captions.vtt_s3_key ? publicMediaUrl(`/${captions.vtt_s3_key}`) : byKind.captions_vtt ?? null,
          cues: captions.cues.map((cue) => ({ startMs: cue.start_ms, endMs: cue.end_ms, body: cue.body })),
        }
      : null,
    sound: sound
      ? {
          id: sound.id,
          title: sound.title,
          reuseAllowed: sound.reuse_allowed && sound.status === "active",
          copyrightState: sound.copyright_state,
          authorUsername: author?.username ?? null,
          authorDisplayName: author?.display_name ?? null,
        }
      : null,
    copyright: copyright ? { result: copyright.result } : null,
    viewer: { isOwner: viewerId === video.creator_id },
  };
}

async function presentSound(sound: SoundRow, viewerId: string | null) {
  const author = await soundAuthor(sound);
  const favorited = viewerId ? await isSoundFavorited(viewerId, sound.id) : false;
  const blocked = reuseBlock(sound);
  return {
    id: sound.id,
    title: sound.title,
    durationMs: sound.duration_ms,
    usageCount: sound.usage_count,
    reuseAllowed: !blocked,
    reuseBlockedReason: blocked?.messageKey ?? null,
    status: sound.status,
    copyrightState: sound.copyright_state,
    previewUrl: sound.preview_s3_key ? publicMediaUrl(`/${sound.preview_s3_key}`) : publicMediaUrl(`/${sound.audio_s3_key}`),
    author: author
      ? { username: author.username, displayName: author.display_name }
      : null,
    viewer: { favorited },
  };
}

export async function initUpload(event: APIGatewayProxyEvent) {
  const user = await requireUser(event);
  const recent = await countRecentUploads(user.id);
  if (recent >= UPLOAD_INIT_HOURLY_LIMIT) {
    throw new MediaFailure("RATE_LIMITED");
  }
  const body = parseBody(event);
  const input: UploadInitInput = {
    filename: asString(body.filename) || "clip.mp4",
    mimeType: asString(body.mimeType) || "video/mp4",
    byteSize: asNumber(body.byteSize),
    durationMs: asNumber(body.durationMs),
    source: (asString(body.source) || "import") as UploadSource,
  };
  if (body.width !== undefined) {
    input.width = asNumber(body.width);
  }
  if (body.height !== undefined) {
    input.height = asNumber(body.height);
  }
  const issues = validateUploadLimits(input);
  if (issues.length > 0) {
    throw new MediaFailure(isBusinessRuleViolation(issues) ? "BUSINESS_RULE" : "VALIDATION_ERROR", issues, issues[0]?.issue);
  }
  if (input.byteSize > IMPORT_MAX_BYTES) {
    throw new MediaFailure("BUSINESS_RULE", [{ field: "byteSize", issue: "import_max_8_gb" }], "import_max_8_gb");
  }

  const videoId = randomUUID();
  const uploadId = randomUUID();
  const s3Key = `uploads/${user.id}/${videoId}/original`;
  const s3UploadId = await createMultipartUpload(s3Key, input.mimeType);
  const expiresAt = new Date(Date.now() + UPLOAD_SESSION_TTL_MS);
  await insertUploadSession({
    uploadId,
    videoId,
    userId: user.id,
    source: input.source,
    s3Bucket: rawBucket(),
    s3Key,
    s3UploadId,
    partSizeBytes: MULTIPART_PART_SIZE_BYTES,
    bytesExpected: input.byteSize,
    durationMs: input.durationMs,
    mimeType: input.mimeType,
    filename: input.filename,
    ...(input.width !== undefined ? { width: input.width } : {}),
    ...(input.height !== undefined ? { height: input.height } : {}),
    expiresAt,
  });
  await recordRateEvent(user.id, "upload_init");
  const partCount = partCountFor(input.byteSize);
  const firstParts = [];
  for (let partNumber = 1; partNumber <= Math.min(partCount, 8); partNumber += 1) {
    firstParts.push({
      partNumber,
      url: await presignUploadPart(s3Key, s3UploadId, partNumber),
    });
  }
  return {
    uploadId,
    videoId,
    protocol: "multipart",
    partSizeBytes: MULTIPART_PART_SIZE_BYTES,
    partCount,
    s3UploadId,
    expiresAt: expiresAt.toISOString(),
    parts: firstParts,
  };
}

export async function getUpload(event: APIGatewayProxyEvent, uploadId: string) {
  const user = await requireUser(event);
  const upload = await getUploadForUser(uploadId, user.id);
  if (!upload) {
    throw new MediaFailure("NOT_FOUND");
  }
  const video = await getVideo(upload.video_id);
  const jobProgress = video?.status === "ready" ? 100 : video?.status === "processing" ? 50 : 0;
  return {
    uploadId: upload.id,
    videoId: upload.video_id,
    status: video?.status ?? upload.status,
    bytesReceived: Number(upload.bytes_received),
    bytesExpected: Number(upload.bytes_expected),
    processingProgressPct: jobProgress,
    moderationState: video?.moderation_state ?? "not_scanned",
  };
}

export async function listUploadParts(event: APIGatewayProxyEvent, uploadId: string) {
  const user = await requireUser(event);
  const upload = await getUploadForUser(uploadId, user.id);
  if (!upload?.s3_upload_id) {
    throw new MediaFailure("NOT_FOUND");
  }
  const uploaded = await listUploadedParts(upload.s3_key, upload.s3_upload_id);
  await upsertUploadedParts(upload.id, uploaded);
  const uploadedNumbers = new Set(uploaded.map((part) => part.partNumber));
  const remaining: Array<{ partNumber: number; url: string }> = [];
  const total = partCountFor(Number(upload.bytes_expected), upload.part_size_bytes);
  for (let partNumber = 1; partNumber <= total; partNumber += 1) {
    if (!uploadedNumbers.has(partNumber)) {
      remaining.push({
        partNumber,
        url: await presignUploadPart(upload.s3_key, upload.s3_upload_id, partNumber),
      });
    }
  }
  return {
    uploadId: upload.id,
    uploaded,
    remaining,
  };
}

export async function requestUploadParts(event: APIGatewayProxyEvent, uploadId: string) {
  const listed = await listUploadParts(event, uploadId);
  const body = parseBody(event);
  const requested = Array.isArray(body.partNumbers)
    ? body.partNumbers.map((value) => Number(value)).filter((value) => Number.isInteger(value) && value >= 1)
    : listed.remaining.map((part) => part.partNumber);
  return {
    uploadId,
    parts: listed.remaining.filter((part) => requested.includes(part.partNumber)),
    uploaded: listed.uploaded,
  };
}

export async function completeUpload(event: APIGatewayProxyEvent, uploadId: string) {
  const user = await requireUser(event);
  const upload = await getUploadForUser(uploadId, user.id);
  if (!upload?.s3_upload_id) {
    throw new MediaFailure("NOT_FOUND");
  }
  if (upload.status === "processing" || upload.status === "completed") {
    const video = await getVideo(upload.video_id);
    return { uploadId, videoId: upload.video_id, status: video?.status ?? "processing" };
  }
  const body = parseBody(event);
  const caption = asString(body.caption).slice(0, 2200);
  const allowSoundReuse = body.allowSoundReuse === undefined ? user.allowSoundReuse : Boolean(body.allowSoundReuse);
  const originalVolume = Math.min(100, Math.max(0, asNumber(body.originalVolume ?? 100) || 0));
  const soundVolume = Math.min(100, Math.max(0, asNumber(body.soundVolume ?? 100) || 0));
  const soundId = asString(body.soundId) || null;
  const soundStartMs = Math.max(0, asNumber(body.soundStartMs ?? 0) || 0);
  const soundEndMs = body.soundEndMs === undefined ? upload.duration_ms_claimed : asNumber(body.soundEndMs);
  if (soundId) {
    const sound = await getSound(soundId);
    if (!sound) {
      throw new MediaFailure("NOT_FOUND", [{ field: "soundId", issue: "missing" }]);
    }
    const blocked = reuseBlock(sound);
    if (blocked) {
      throw blocked;
    }
  }

  const uploaded = await listUploadedParts(upload.s3_key, upload.s3_upload_id);
  const expectedParts = partCountFor(Number(upload.bytes_expected), upload.part_size_bytes);
  if (uploaded.length < expectedParts) {
    throw new MediaFailure("CONFLICT", [{ field: "parts", issue: "incomplete" }]);
  }
  await completeMultipartUpload(upload.s3_key, upload.s3_upload_id, uploaded);
  const head = await headRawObject(upload.s3_key);
  if (head.contentLength <= 0 || head.contentLength > IMPORT_MAX_BYTES) {
    throw new MediaFailure("BUSINESS_RULE", [{ field: "byteSize", issue: "import_max_8_gb" }], "import_max_8_gb");
  }
  await upsertUploadedParts(upload.id, uploaded);
  await markUploadStatus(upload.id, "processing", head.contentLength);
  await savePublishMetadata({
    videoId: upload.video_id,
    caption,
    allowSoundReuse,
    originalVolume,
    soundVolume,
    soundId,
    soundStartMs,
    soundEndMs: soundId ? soundEndMs : null,
    coverKey: asString(body.coverKey) || null,
    ownerUserId: user.id,
    processedBucket: processedBucket(),
  });
  await insertUploadJob({
    uploadId: upload.id,
    videoId: upload.video_id,
    userId: user.id,
    s3Key: upload.s3_key,
    bytesExpected: Number(upload.bytes_expected),
  });
  await startProcessingPipeline({
    videoId: upload.video_id,
    rawKey: upload.s3_key,
    durationMs: upload.duration_ms_claimed,
    height: null,
  });
  return { uploadId, videoId: upload.video_id, status: "processing" };
}

export async function abortUpload(event: APIGatewayProxyEvent, uploadId: string) {
  const user = await requireUser(event);
  const upload = await getUploadForUser(uploadId, user.id);
  if (!upload) {
    throw new MediaFailure("NOT_FOUND");
  }
  if (upload.s3_upload_id && upload.status !== "processing" && upload.status !== "completed") {
    await abortMultipartUpload(upload.s3_key, upload.s3_upload_id);
  }
  await markUploadStatus(upload.id, "aborted");
  await setVideoState({ videoId: upload.video_id, status: "failed", failureCode: "aborted" });
  return { uploadId, status: "aborted" };
}

export async function listMine(event: APIGatewayProxyEvent) {
  const user = await requireUser(event);
  const status = event.queryStringParameters?.status ?? null;
  const cursor = event.queryStringParameters?.cursor ?? null;
  const rows = await listMyVideos(user.id, status, cursor, 20);
  const hasMore = rows.length > 20;
  const page = hasMore ? rows.slice(0, 20) : rows;
  const data = [];
  for (const row of page) {
    data.push(await presentVideo(row, user.id));
  }
  const notifications = await listPendingNotifications(user.id);
  await markNotificationsDelivered(
    user.id,
    notifications.map((item) => item.id),
  );
  return {
    data,
    page: {
      nextCursor: hasMore ? page[page.length - 1]?.created_at.toISOString() ?? null : null,
      hasMore,
      limit: 20,
    },
    notifications: notifications.map((item) => ({
      id: item.id,
      videoId: item.video_id,
      kind: item.kind,
      createdAt: item.created_at,
    })),
  };
}

export async function getVideoForViewer(event: APIGatewayProxyEvent, videoId: string) {
  const user = await requireUser(event);
  const video = await getVideo(videoId);
  if (!video) {
    throw new MediaFailure("NOT_FOUND");
  }
  if (video.creator_id !== user.id && video.status !== "ready") {
    throw new MediaFailure("NOT_FOUND");
  }
  return presentVideo(video, user.id);
}

export async function patchCaptions(event: APIGatewayProxyEvent, videoId: string) {
  const user = await requireUser(event);
  const video = await getVideo(videoId);
  if (!video) {
    throw new MediaFailure("NOT_FOUND");
  }
  if (video.creator_id !== user.id) {
    throw new MediaFailure("FORBIDDEN", [], "captions_owner_only");
  }
  const body = parseBody(event);
  const locale = asString(body.locale) === "ro" ? "ro" : "en";
  const cuesRaw = Array.isArray(body.cues) ? body.cues : [];
  const cues = cuesRaw.map((cue) => {
    const item = cue as Record<string, unknown>;
    return {
      startMs: asNumber(item.startMs),
      endMs: asNumber(item.endMs),
      body: asString(item.body).slice(0, 200),
    };
  });
  if (cues.some((cue) => !cue.body || cue.endMs <= cue.startMs)) {
    throw new MediaFailure("VALIDATION_ERROR", [{ field: "cues", issue: "invalid" }]);
  }
  const vttKey = `videos/${videoId}/captions/live.vtt`;
  await putProcessedObject(vttKey, serializeVtt(cues), "text/vtt");
  await replaceCreatorCaptions({ videoId, locale, cues, vttKey });
  return getVideoForViewer(event, videoId);
}

export async function downloadVideo(event: APIGatewayProxyEvent, videoId: string) {
  const user = await requireUser(event);
  const video = await getVideo(videoId);
  if (!video || video.status !== "ready") {
    throw new MediaFailure("NOT_FOUND");
  }
  if (!video.allow_download && video.creator_id !== user.id) {
    throw new MediaFailure("FORBIDDEN");
  }
  const assets = await listVideoAssets(videoId);
  const download = assets.find((asset) => asset.kind === "mp4_download");
  if (!download) {
    throw new MediaFailure("BUSINESS_RULE", [], "download_unavailable");
  }
  const expires = Math.floor(Date.now() / 1000) + 15 * 60;
  const signed =
    process.env.CHAMEY_CLOUDFRONT_KEY_PAIR_ID && process.env.CHAMEY_CLOUDFRONT_PRIVATE_KEY
      ? signCloudFrontUrl(download.cloudfront_path, expires)
      : publicMediaUrl(download.cloudfront_path);
  return {
    url: signed,
    expiresAt: new Date(expires * 1000).toISOString(),
    watermark: "Chamey",
  };
}

export async function getSoundForViewer(event: APIGatewayProxyEvent, soundId: string) {
  const user = await requireUser(event);
  const sound = await getSound(soundId);
  if (!sound || sound.status === "deleted") {
    throw new MediaFailure("NOT_FOUND");
  }
  return presentSound(sound, user.id);
}

export async function favorite(event: APIGatewayProxyEvent, soundId: string) {
  const user = await requireUser(event);
  const sound = await getSound(soundId);
  if (!sound) {
    throw new MediaFailure("NOT_FOUND");
  }
  await favoriteSound(user.id, soundId);
  return presentSound(sound, user.id);
}

export async function unfavorite(event: APIGatewayProxyEvent, soundId: string) {
  const user = await requireUser(event);
  const sound = await getSound(soundId);
  if (!sound) {
    throw new MediaFailure("NOT_FOUND");
  }
  await unfavoriteSound(user.id, soundId);
  return presentSound(sound, user.id);
}

export async function listFavorites(event: APIGatewayProxyEvent) {
  const user = await requireUser(event);
  const cursor = event.queryStringParameters?.cursor ?? null;
  const rows = await listFavoriteSounds(user.id, cursor, 20);
  const hasMore = rows.length > 20;
  const page = hasMore ? rows.slice(0, 20) : rows;
  const data = [];
  for (const row of page) {
    data.push(await presentSound(row, user.id));
  }
  return {
    data,
    page: {
      nextCursor: hasMore ? page[page.length - 1]?.favorited_at.toISOString() ?? null : null,
      hasMore,
      limit: 20,
    },
  };
}

export async function listVideosForSound(event: APIGatewayProxyEvent, soundId: string) {
  const user = await requireUser(event);
  const sound = await getSound(soundId);
  if (!sound) {
    throw new MediaFailure("NOT_FOUND");
  }
  const cursor = event.queryStringParameters?.cursor ?? null;
  const rows = await listSoundVideos(soundId, cursor, 20);
  const hasMore = rows.length > 20;
  const page = hasMore ? rows.slice(0, 20) : rows;
  const data = [];
  for (const row of page) {
    data.push(await presentVideo(row, user.id));
  }
  return {
    data,
    page: {
      nextCursor: hasMore ? page[page.length - 1]?.created_at.toISOString() ?? null : null,
      hasMore,
      limit: 20,
    },
  };
}

export function requestHash(event: APIGatewayProxyEvent): string {
  return createHash("sha256").update(event.body ?? "").digest("hex");
}

export function idempotencyKey(event: APIGatewayProxyEvent): string | null {
  return headerValue(event.headers, "Idempotency-Key") ?? null;
}
