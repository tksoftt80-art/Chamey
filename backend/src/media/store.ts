import type pg from "pg";
import { withClient } from "../db/pool.js";

export type StoredUserRef = {
  id: string;
  username: string;
  displayName: string;
  allowSoundReuse: boolean;
  status: string;
};

export type VideoRow = {
  id: string;
  creator_id: string;
  status: string;
  visibility: string;
  caption: string;
  sound_id: string | null;
  allow_sound_reuse: boolean;
  original_audio_volume: number;
  duration_ms: number | null;
  source: string;
  width: number | null;
  height: number | null;
  allow_download: boolean;
  moderation_state: string;
  failure_code: string | null;
  published_at: Date | null;
  created_at: Date;
};

export type UploadRow = {
  id: string;
  video_id: string;
  user_id: string;
  source: "in_app" | "import";
  protocol: string;
  s3_bucket: string;
  s3_key: string;
  s3_upload_id: string | null;
  part_size_bytes: number;
  bytes_expected: string | number;
  bytes_received: string | number;
  duration_ms_claimed: number;
  mime_type: string;
  filename: string;
  status: string;
  expires_at: Date;
};

export type SoundRow = {
  id: string;
  origin_video_id: string | null;
  artist_user_id: string | null;
  title: string;
  duration_ms: number;
  audio_s3_key: string;
  preview_s3_key: string | null;
  waveform_s3_key: string | null;
  fingerprint: string | null;
  usage_count: number;
  reuse_allowed: boolean;
  status: string;
  copyright_state: string;
};

export async function findUserBySub(sub: string): Promise<StoredUserRef | null> {
  return withClient(async (client) => {
    const result = await client.query<StoredUserRef>(
      `SELECT u.id, p.username, p.display_name AS "displayName", u.allow_sound_reuse AS "allowSoundReuse", u.status
       FROM users u
       JOIN profiles p ON p.user_id = u.id
       WHERE u.cognito_sub = $1`,
      [sub],
    );
    return result.rows[0] ?? null;
  });
}

export async function countRecentUploads(userId: string): Promise<number> {
  return withClient(async (client) => {
    const result = await client.query<{ count: string }>(
      `SELECT COUNT(*)::text AS count
       FROM media_rate_events
       WHERE user_id = $1 AND bucket = 'upload_init' AND created_at > now() - interval '1 hour'`,
      [userId],
    );
    return Number(result.rows[0]?.count ?? 0);
  });
}

export async function recordRateEvent(userId: string, bucket: string): Promise<void> {
  await withClient(async (client) => {
    await client.query(`INSERT INTO media_rate_events (user_id, bucket) VALUES ($1, $2)`, [userId, bucket]);
  });
}

export async function insertUploadSession(input: {
  uploadId: string;
  videoId: string;
  userId: string;
  source: "in_app" | "import";
  s3Bucket: string;
  s3Key: string;
  s3UploadId: string;
  partSizeBytes: number;
  bytesExpected: number;
  durationMs: number;
  mimeType: string;
  filename: string;
  width?: number | undefined;
  height?: number | undefined;
  expiresAt: Date;
}): Promise<{ uploadId: string; videoId: string }> {
  return withClient(async (client) => {
    await client.query("BEGIN");
    try {
      await client.query(
        `INSERT INTO videos (id, creator_id, status, source, duration_ms, width, height, allow_sound_reuse)
         VALUES ($1, $2, 'uploading', $3, $4, $5, $6, (SELECT allow_sound_reuse FROM users WHERE id = $2))`,
        [input.videoId, input.userId, input.source, input.durationMs, input.width ?? null, input.height ?? null],
      );
      await client.query(
        `INSERT INTO upload_sessions (
           id, video_id, user_id, source, protocol, s3_bucket, s3_key, s3_upload_id,
           part_size_bytes, bytes_expected, duration_ms_claimed, mime_type, filename, status, expires_at
         ) VALUES ($1,$2,$3,$4,'multipart',$5,$6,$7,$8,$9,$10,$11,$12,'issued',$13)`,
        [
          input.uploadId,
          input.videoId,
          input.userId,
          input.source,
          input.s3Bucket,
          input.s3Key,
          input.s3UploadId,
          input.partSizeBytes,
          input.bytesExpected,
          input.durationMs,
          input.mimeType,
          input.filename,
          input.expiresAt.toISOString(),
        ],
      );
      await client.query("COMMIT");
      return { uploadId: input.uploadId, videoId: input.videoId };
    } catch (error) {
      await client.query("ROLLBACK");
      throw error;
    }
  });
}

export async function getUploadForUser(uploadId: string, userId: string): Promise<UploadRow | null> {
  return withClient(async (client) => {
    const result = await client.query<UploadRow>(
      `SELECT * FROM upload_sessions WHERE id = $1 AND user_id = $2`,
      [uploadId, userId],
    );
    return result.rows[0] ?? null;
  });
}

export async function getUploadById(uploadId: string): Promise<UploadRow | null> {
  return withClient(async (client) => {
    const result = await client.query<UploadRow>(`SELECT * FROM upload_sessions WHERE id = $1`, [uploadId]);
    return result.rows[0] ?? null;
  });
}

export async function markUploadStatus(uploadId: string, status: string, bytesReceived?: number): Promise<void> {
  await withClient(async (client) => {
    await client.query(
      `UPDATE upload_sessions
       SET status = $2,
           bytes_received = COALESCE($3, bytes_received),
           updated_at = now()
       WHERE id = $1`,
      [uploadId, status, bytesReceived ?? null],
    );
  });
}

export async function upsertUploadedParts(
  uploadId: string,
  parts: Array<{ partNumber: number; etag: string; byteSize: number }>,
): Promise<void> {
  await withClient(async (client) => {
    for (const part of parts) {
      await client.query(
        `INSERT INTO upload_parts (upload_session_id, part_number, etag, byte_size, status, updated_at)
         VALUES ($1, $2, $3, $4, 'uploaded', now())
         ON CONFLICT (upload_session_id, part_number)
         DO UPDATE SET etag = EXCLUDED.etag, byte_size = EXCLUDED.byte_size, status = 'uploaded', updated_at = now()`,
        [uploadId, part.partNumber, part.etag, part.byteSize],
      );
    }
  });
}

export async function savePublishMetadata(input: {
  videoId: string;
  caption: string;
  allowSoundReuse: boolean;
  originalVolume: number;
  soundVolume: number;
  soundId: string | null;
  soundStartMs: number;
  soundEndMs: number | null;
  coverKey: string | null;
  ownerUserId: string;
  processedBucket: string;
}): Promise<void> {
  await withClient(async (client) => {
    await client.query("BEGIN");
    try {
      let coverAssetId: string | null = null;
      if (input.coverKey) {
        const asset = await client.query<{ id: string }>(
          `INSERT INTO media_assets (owner_user_id, kind, s3_bucket, s3_key, mime_type, byte_size)
           VALUES ($1, 'cover', $2, $3, 'image/jpeg', 0)
           RETURNING id`,
          [input.ownerUserId, input.processedBucket, input.coverKey],
        );
        coverAssetId = asset.rows[0]?.id ?? null;
      }
      await client.query(
        `UPDATE videos
         SET caption = $2,
             allow_sound_reuse = $3,
             original_audio_volume = $4,
             sound_id = $5,
             cover_asset_id = COALESCE($6, cover_asset_id),
             status = 'processing',
             updated_at = now()
         WHERE id = $1`,
        [
          input.videoId,
          input.caption,
          input.allowSoundReuse,
          input.originalVolume,
          input.soundId,
          coverAssetId,
        ],
      );
      if (input.soundId && input.soundEndMs && input.soundEndMs > input.soundStartMs) {
        await client.query(
          `INSERT INTO video_sounds (video_id, sound_id, start_ms, end_ms, original_volume, sound_volume)
           VALUES ($1, $2, $3, $4, $5, $6)
           ON CONFLICT (video_id) DO UPDATE SET
             sound_id = EXCLUDED.sound_id,
             start_ms = EXCLUDED.start_ms,
             end_ms = EXCLUDED.end_ms,
             original_volume = EXCLUDED.original_volume,
             sound_volume = EXCLUDED.sound_volume`,
          [
            input.videoId,
            input.soundId,
            input.soundStartMs,
            input.soundEndMs,
            input.originalVolume,
            input.soundVolume,
          ],
        );
      }
      await client.query("COMMIT");
    } catch (error) {
      await client.query("ROLLBACK");
      throw error;
    }
  });
}

export async function insertUploadJob(input: {
  uploadId: string;
  videoId: string;
  userId: string;
  s3Key: string;
  bytesExpected: number;
}): Promise<string> {
  return withClient(async (client) => {
    const result = await client.query<{ id: string }>(
      `INSERT INTO upload_jobs (
         upload_session_id, video_id, user_id, s3_key_original, bytes_expected, bytes_received, status
       ) VALUES ($1,$2,$3,$4,$5,$5,'processing')
       RETURNING id`,
      [input.uploadId, input.videoId, input.userId, input.s3Key, input.bytesExpected],
    );
    const id = result.rows[0]?.id;
    if (!id) {
      throw new Error("upload job insert failed");
    }
    return id;
  });
}

export async function updateJobIds(input: {
  videoId: string;
  mediaConvertJobId?: string;
  rekognitionJobId?: string;
  transcribeJobName?: string;
  progress?: number;
  status?: string;
  errorCode?: string | null;
}): Promise<void> {
  await withClient(async (client) => {
    await client.query(
      `UPDATE upload_jobs
       SET mediaconvert_job_id = COALESCE($2, mediaconvert_job_id),
           rekognition_job_id = COALESCE($3, rekognition_job_id),
           transcribe_job_name = COALESCE($4, transcribe_job_name),
           processing_progress_pct = COALESCE($5, processing_progress_pct),
           status = COALESCE($6, status),
           error_code = COALESCE($7, error_code),
           updated_at = now()
       WHERE video_id = $1`,
      [
        input.videoId,
        input.mediaConvertJobId ?? null,
        input.rekognitionJobId ?? null,
        input.transcribeJobName ?? null,
        input.progress ?? null,
        input.status ?? null,
        input.errorCode ?? null,
      ],
    );
  });
}

export async function findJobByMediaConvertId(jobId: string) {
  return withClient(async (client) => {
    const result = await client.query<{
      id: string;
      video_id: string;
      user_id: string;
      rekognition_job_id: string | null;
      transcribe_job_name: string | null;
    }>(`SELECT id, video_id, user_id, rekognition_job_id, transcribe_job_name FROM upload_jobs WHERE mediaconvert_job_id = $1`, [
      jobId,
    ]);
    return result.rows[0] ?? null;
  });
}

export async function findJobByVideoId(videoId: string) {
  return withClient(async (client) => {
    const result = await client.query<{
      id: string;
      video_id: string;
      user_id: string;
      mediaconvert_job_id: string | null;
      rekognition_job_id: string | null;
      transcribe_job_name: string | null;
      status: string;
    }>(
      `SELECT id, video_id, user_id, mediaconvert_job_id, rekognition_job_id, transcribe_job_name, status
       FROM upload_jobs WHERE video_id = $1 ORDER BY created_at DESC LIMIT 1`,
      [videoId],
    );
    return result.rows[0] ?? null;
  });
}

export async function findJobByRekognitionId(jobId: string) {
  return withClient(async (client) => {
    const result = await client.query<{ video_id: string; user_id: string }>(
      `SELECT video_id, user_id FROM upload_jobs WHERE rekognition_job_id = $1`,
      [jobId],
    );
    return result.rows[0] ?? null;
  });
}

export async function findJobByTranscribeName(jobName: string) {
  return withClient(async (client) => {
    const result = await client.query<{ video_id: string }>(
      `SELECT video_id FROM upload_jobs WHERE transcribe_job_name = $1`,
      [jobName],
    );
    return result.rows[0] ?? null;
  });
}

export async function getVideo(videoId: string): Promise<VideoRow | null> {
  return withClient(async (client) => {
    const result = await client.query<VideoRow>(`SELECT * FROM videos WHERE id = $1 AND deleted_at IS NULL`, [videoId]);
    return result.rows[0] ?? null;
  });
}

export async function listMyVideos(userId: string, status: string | null, cursor: string | null, limit: number) {
  return withClient(async (client) => {
    const result = await client.query<VideoRow>(
      `SELECT * FROM videos
       WHERE creator_id = $1
         AND deleted_at IS NULL
         AND ($2::text IS NULL OR status = $2)
         AND ($3::timestamptz IS NULL OR created_at < $3::timestamptz)
       ORDER BY created_at DESC
       LIMIT $4`,
      [userId, status, cursor, limit + 1],
    );
    return result.rows;
  });
}

export async function listVideoAssets(videoId: string) {
  return withClient(async (client) => {
    const result = await client.query<{ kind: string; cloudfront_path: string; s3_key: string }>(
      `SELECT kind, cloudfront_path, s3_key FROM video_assets WHERE video_id = $1`,
      [videoId],
    );
    return result.rows;
  });
}

export async function upsertVideoAsset(input: {
  videoId: string;
  kind: string;
  s3Key: string;
  cloudfrontPath: string;
}): Promise<void> {
  await withClient(async (client) => {
    await client.query(
      `INSERT INTO video_assets (video_id, kind, s3_key, cloudfront_path, ready_at)
       VALUES ($1, $2, $3, $4, now())
       ON CONFLICT (video_id, kind)
       DO UPDATE SET s3_key = EXCLUDED.s3_key, cloudfront_path = EXCLUDED.cloudfront_path, ready_at = now()`,
      [input.videoId, input.kind, input.s3Key, input.cloudfrontPath],
    );
  });
}

export async function getSound(soundId: string): Promise<SoundRow | null> {
  return withClient(async (client) => {
    const result = await client.query<SoundRow>(`SELECT * FROM sounds WHERE id = $1`, [soundId]);
    return result.rows[0] ?? null;
  });
}

export async function insertOriginalSound(input: {
  videoId: string;
  artistUserId: string;
  title: string;
  durationMs: number;
  audioKey: string;
  reuseAllowed: boolean;
}): Promise<string> {
  return withClient(async (client) => {
    const result = await client.query<{ id: string }>(
      `INSERT INTO sounds (
         origin_video_id, artist_user_id, title, duration_ms, audio_s3_key, preview_s3_key,
         reuse_allowed, status, copyright_state
       ) VALUES ($1,$2,$3,$4,$5,$5,$6,'processing','pending')
       RETURNING id`,
      [input.videoId, input.artistUserId, input.title, input.durationMs, input.audioKey, input.reuseAllowed],
    );
    const id = result.rows[0]?.id;
    if (!id) {
      throw new Error("sound insert failed");
    }
    await client.query(`UPDATE videos SET sound_id = $2, updated_at = now() WHERE id = $1 AND sound_id IS NULL`, [
      input.videoId,
      id,
    ]);
    return id;
  });
}

export async function updateSoundCopyright(input: {
  soundId: string;
  fingerprint: string;
  copyrightState: string;
  status: string;
  reuseAllowed: boolean;
}): Promise<void> {
  await withClient(async (client) => {
    await client.query(
      `UPDATE sounds
       SET fingerprint = $2,
           copyright_state = $3,
           status = $4,
           reuse_allowed = $5,
           updated_at = now()
       WHERE id = $1`,
      [input.soundId, input.fingerprint, input.copyrightState, input.status, input.reuseAllowed],
    );
  });
}

export async function insertCopyrightCheck(input: {
  videoId: string;
  soundId: string | null;
  vendor: string;
  vendorJobId: string | null;
  result: string;
  matchedTitle: string | null;
  matchedArtist: string | null;
  confidence: number | null;
  fingerprint: string;
}): Promise<void> {
  await withClient(async (client) => {
    await client.query(
      `INSERT INTO sound_copyright_checks (
         sound_id, video_id, engine, vendor, vendor_job_id, result,
         matched_title, matched_artist, confidence, fingerprint, finished_at
       ) VALUES ($1,$2,'fingerprint',$3,$4,$5,$6,$7,$8,$9, now())`,
      [
        input.soundId,
        input.videoId,
        input.vendor,
        input.vendorJobId,
        input.result,
        input.matchedTitle,
        input.matchedArtist,
        input.confidence,
        input.fingerprint,
      ],
    );
  });
}

export async function latestCopyrightCheck(videoId: string) {
  return withClient(async (client) => {
    const result = await client.query<{ result: string }>(
      `SELECT result FROM sound_copyright_checks WHERE video_id = $1 ORDER BY created_at DESC LIMIT 1`,
      [videoId],
    );
    return result.rows[0] ?? null;
  });
}

export async function blockedFingerprints(): Promise<string[]> {
  return withClient(async (client) => {
    const result = await client.query<{ fingerprint: string }>(
      `SELECT fingerprint FROM sounds
       WHERE fingerprint IS NOT NULL AND (copyright_state IN ('match','blocked') OR status = 'copyright_blocked')`,
    );
    return result.rows.map((row) => row.fingerprint);
  });
}

export async function setVideoState(input: {
  videoId: string;
  status: string;
  moderationState?: string;
  failureCode?: string | null;
  published?: boolean;
}): Promise<void> {
  await withClient(async (client) => {
    await client.query(
      `UPDATE videos
       SET status = $2,
           moderation_state = COALESCE($3, moderation_state),
           failure_code = $4,
           published_at = CASE WHEN $5 THEN COALESCE(published_at, now()) ELSE published_at END,
           updated_at = now()
       WHERE id = $1`,
      [input.videoId, input.status, input.moderationState ?? null, input.failureCode ?? null, input.published ?? false],
    );
  });
}

export async function insertProcessingNotification(userId: string, videoId: string, kind: string): Promise<void> {
  await withClient(async (client) => {
    await client.query(
      `INSERT INTO processing_notifications (user_id, video_id, kind) VALUES ($1, $2, $3)`,
      [userId, videoId, kind],
    );
  });
}

export async function listPendingNotifications(userId: string) {
  return withClient(async (client) => {
    const result = await client.query<{ id: string; video_id: string; kind: string; created_at: Date }>(
      `SELECT id, video_id, kind, created_at
       FROM processing_notifications
       WHERE user_id = $1 AND delivered_at IS NULL
       ORDER BY created_at DESC`,
      [userId],
    );
    return result.rows;
  });
}

export async function markNotificationsDelivered(userId: string, ids: string[]): Promise<void> {
  if (ids.length === 0) {
    return;
  }
  await withClient(async (client) => {
    await client.query(
      `UPDATE processing_notifications SET delivered_at = now() WHERE user_id = $1 AND id = ANY($2::uuid[])`,
      [userId, ids],
    );
  });
}

export async function favoriteSound(userId: string, soundId: string): Promise<void> {
  await withClient(async (client) => {
    await client.query(
      `INSERT INTO sound_favorites (user_id, sound_id) VALUES ($1, $2) ON CONFLICT DO NOTHING`,
      [userId, soundId],
    );
  });
}

export async function unfavoriteSound(userId: string, soundId: string): Promise<void> {
  await withClient(async (client) => {
    await client.query(`DELETE FROM sound_favorites WHERE user_id = $1 AND sound_id = $2`, [userId, soundId]);
  });
}

export async function isSoundFavorited(userId: string, soundId: string): Promise<boolean> {
  return withClient(async (client) => {
    const result = await client.query(`SELECT 1 FROM sound_favorites WHERE user_id = $1 AND sound_id = $2`, [
      userId,
      soundId,
    ]);
    return (result.rowCount ?? 0) > 0;
  });
}

export async function listFavoriteSounds(userId: string, cursor: string | null, limit: number) {
  return withClient(async (client) => {
    const result = await client.query<SoundRow & { favorited_at: Date }>(
      `SELECT s.*, f.created_at AS favorited_at
       FROM sound_favorites f
       JOIN sounds s ON s.id = f.sound_id
       WHERE f.user_id = $1
         AND ($2::timestamptz IS NULL OR f.created_at < $2::timestamptz)
       ORDER BY f.created_at DESC
       LIMIT $3`,
      [userId, cursor, limit + 1],
    );
    return result.rows;
  });
}

export async function listSoundVideos(soundId: string, cursor: string | null, limit: number) {
  return withClient(async (client) => {
    const result = await client.query<VideoRow>(
      `SELECT * FROM videos
       WHERE sound_id = $1 AND status = 'ready' AND deleted_at IS NULL
         AND ($2::timestamptz IS NULL OR created_at < $2::timestamptz)
       ORDER BY created_at DESC
       LIMIT $3`,
      [soundId, cursor, limit + 1],
    );
    return result.rows;
  });
}

export async function soundAuthor(sound: SoundRow) {
  if (!sound.artist_user_id) {
    return null;
  }
  return withClient(async (client) => {
    const result = await client.query<{ username: string; display_name: string }>(
      `SELECT username, display_name FROM profiles WHERE user_id = $1`,
      [sound.artist_user_id],
    );
    return result.rows[0] ?? null;
  });
}

export async function getCaptionTrack(videoId: string) {
  return withClient(async (client) => {
    const track = await client.query<{
      id: string;
      locale: string;
      source: string;
      status: string;
      vtt_s3_key: string | null;
    }>(
      `SELECT id, locale, source, status, vtt_s3_key
       FROM caption_tracks
       WHERE video_id = $1
       ORDER BY CASE source WHEN 'creator' THEN 0 ELSE 1 END, updated_at DESC
       LIMIT 1`,
      [videoId],
    );
    const row = track.rows[0];
    if (!row) {
      return null;
    }
    const cues = await client.query<{ start_ms: number; end_ms: number; body: string; position: number }>(
      `SELECT start_ms, end_ms, body, position FROM caption_cues WHERE track_id = $1 ORDER BY position, start_ms`,
      [row.id],
    );
    return { ...row, cues: cues.rows };
  });
}

export async function replaceCreatorCaptions(input: {
  videoId: string;
  locale: string;
  cues: Array<{ startMs: number; endMs: number; body: string }>;
  vttKey: string;
}): Promise<void> {
  await withClient(async (client) => {
    await client.query("BEGIN");
    try {
      const track = await client.query<{ id: string }>(
        `INSERT INTO caption_tracks (video_id, locale, source, status, vtt_s3_key, updated_at)
         VALUES ($1, $2, 'creator', 'ready', $3, now())
         ON CONFLICT (video_id, locale, source)
         DO UPDATE SET status = 'ready', vtt_s3_key = EXCLUDED.vtt_s3_key, updated_at = now()
         RETURNING id`,
        [input.videoId, input.locale, input.vttKey],
      );
      const trackId = track.rows[0]?.id;
      if (!trackId) {
        throw new Error("caption track upsert failed");
      }
      await client.query(`DELETE FROM caption_cues WHERE track_id = $1`, [trackId]);
      for (const [index, cue] of input.cues.entries()) {
        await client.query(
          `INSERT INTO caption_cues (track_id, start_ms, end_ms, body, position) VALUES ($1,$2,$3,$4,$5)`,
          [trackId, cue.startMs, cue.endMs, cue.body, index],
        );
      }
      await client.query("COMMIT");
    } catch (error) {
      await client.query("ROLLBACK");
      throw error;
    }
  });
}

export async function saveTranscribeCaptions(input: {
  videoId: string;
  locale: string;
  jobName: string;
  vttKey: string;
  cues: Array<{ startMs: number; endMs: number; body: string }>;
  status: "ready" | "failed";
}): Promise<void> {
  await withClient(async (client) => {
    await client.query("BEGIN");
    try {
      const track = await client.query<{ id: string }>(
        `INSERT INTO caption_tracks (video_id, locale, source, status, vtt_s3_key, transcribe_job_name, updated_at)
         VALUES ($1,$2,'transcribe',$3,$4,$5, now())
         ON CONFLICT (video_id, locale, source)
         DO UPDATE SET status = EXCLUDED.status, vtt_s3_key = EXCLUDED.vtt_s3_key,
                       transcribe_job_name = EXCLUDED.transcribe_job_name, updated_at = now()
         RETURNING id`,
        [input.videoId, input.locale, input.status, input.vttKey, input.jobName],
      );
      const trackId = track.rows[0]?.id;
      if (trackId && input.status === "ready") {
        await client.query(`DELETE FROM caption_cues WHERE track_id = $1`, [trackId]);
        for (const [index, cue] of input.cues.entries()) {
          await client.query(
            `INSERT INTO caption_cues (track_id, start_ms, end_ms, body, position) VALUES ($1,$2,$3,$4,$5)`,
            [trackId, cue.startMs, cue.endMs, cue.body, index],
          );
        }
      }
      await client.query("COMMIT");
    } catch (error) {
      await client.query("ROLLBACK");
      throw error;
    }
  });
}

export async function incrementSoundUsage(soundId: string): Promise<void> {
  await withClient(async (client) => {
    await client.query(`UPDATE sounds SET usage_count = usage_count + 1, updated_at = now() WHERE id = $1`, [soundId]);
  });
}

export async function withMediaClient<T>(fn: (client: pg.PoolClient) => Promise<T>): Promise<T> {
  return withClient(fn);
}
