export const STAGE3_MIGRATION_ID = "003_stage3_media";

export const STAGE3_MIGRATION_SQL = `
CREATE TABLE IF NOT EXISTS media_assets (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  owner_user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  kind text NOT NULL CHECK (kind IN ('avatar','cover','dm_image','kyc','live_cover','other')),
  s3_bucket text NOT NULL,
  s3_key text NOT NULL,
  mime_type text NOT NULL,
  byte_size bigint NOT NULL CHECK (byte_size >= 0),
  width integer NULL,
  height integer NULL,
  checksum_sha256 text NULL,
  rekognition_status text NOT NULL DEFAULT 'not_scanned',
  created_at timestamptz NOT NULL DEFAULT now(),
  deleted_at timestamptz NULL
);

CREATE TABLE IF NOT EXISTS videos (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  creator_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  status text NOT NULL CHECK (status IN ('uploading','processing','ready','failed','blocked','deleted')),
  visibility text NOT NULL DEFAULT 'public' CHECK (visibility IN ('public','followers','private')),
  caption varchar(2200) NOT NULL DEFAULT '',
  sound_id uuid NULL,
  allow_sound_reuse boolean NOT NULL DEFAULT true,
  original_audio_volume smallint NOT NULL DEFAULT 100 CHECK (original_audio_volume BETWEEN 0 AND 100),
  cover_asset_id uuid NULL REFERENCES media_assets(id),
  duration_ms integer NULL CHECK (duration_ms IS NULL OR (duration_ms > 0 AND duration_ms <= 3600000)),
  source text NOT NULL DEFAULT 'import' CHECK (source IN ('in_app','import')),
  width integer NULL,
  height integer NULL,
  allow_comments boolean NOT NULL DEFAULT true,
  allow_duet boolean NOT NULL DEFAULT false,
  allow_mirror boolean NOT NULL DEFAULT false,
  allow_quote boolean NOT NULL DEFAULT false,
  allow_repost boolean NOT NULL DEFAULT true,
  media_kind text NOT NULL DEFAULT 'video' CHECK (media_kind IN ('video','frames','day')),
  allow_download boolean NOT NULL DEFAULT true,
  maturity text NOT NULL DEFAULT 'general' CHECK (maturity IN ('general','teen','mature')),
  language text NULL,
  location_label text NULL,
  scheduled_at timestamptz NULL,
  published_at timestamptz NULL,
  view_count bigint NOT NULL DEFAULT 0 CHECK (view_count >= 0),
  like_count integer NOT NULL DEFAULT 0 CHECK (like_count >= 0),
  comment_count integer NOT NULL DEFAULT 0 CHECK (comment_count >= 0),
  share_count integer NOT NULL DEFAULT 0 CHECK (share_count >= 0),
  bookmark_count integer NOT NULL DEFAULT 0 CHECK (bookmark_count >= 0),
  moderation_state text NOT NULL DEFAULT 'not_scanned' CHECK (moderation_state IN ('not_scanned','clean','flagged','blocked')),
  failure_code text NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  deleted_at timestamptz NULL
);

CREATE INDEX IF NOT EXISTS videos_creator_status_published_idx
  ON videos (creator_id, status, published_at DESC);
CREATE INDEX IF NOT EXISTS videos_status_published_idx
  ON videos (status, published_at DESC)
  WHERE status = 'ready';
CREATE INDEX IF NOT EXISTS videos_moderation_idx
  ON videos (moderation_state)
  WHERE moderation_state IN ('not_scanned','flagged');

CREATE TABLE IF NOT EXISTS sounds (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  origin_video_id uuid NULL REFERENCES videos(id) ON DELETE SET NULL,
  artist_user_id uuid NULL REFERENCES users(id) ON DELETE SET NULL,
  title text NOT NULL,
  duration_ms integer NOT NULL CHECK (duration_ms > 0),
  audio_s3_key text NOT NULL,
  preview_s3_key text NULL,
  waveform_s3_key text NULL,
  fingerprint text NULL,
  usage_count integer NOT NULL DEFAULT 0 CHECK (usage_count >= 0),
  reuse_allowed boolean NOT NULL DEFAULT true,
  status text NOT NULL CHECK (status IN ('processing','active','reuse_disabled','blocked','copyright_blocked','deleted')),
  copyright_state text NOT NULL DEFAULT 'pending' CHECK (copyright_state IN ('pending','clear','match','licensed','blocked')),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS sounds_artist_created_idx ON sounds (artist_user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS sounds_status_usage_idx ON sounds (status, usage_count DESC);
CREATE INDEX IF NOT EXISTS sounds_fingerprint_idx ON sounds (fingerprint) WHERE fingerprint IS NOT NULL;

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_constraint WHERE conname = 'videos_sound_id_fkey'
  ) THEN
    ALTER TABLE videos
      ADD CONSTRAINT videos_sound_id_fkey FOREIGN KEY (sound_id) REFERENCES sounds(id);
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS sound_assets (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  sound_id uuid NOT NULL REFERENCES sounds(id) ON DELETE CASCADE,
  kind text NOT NULL CHECK (kind IN ('full_aac','preview_aac','waveform_json')),
  s3_key text NOT NULL,
  cloudfront_path text NOT NULL,
  ready_at timestamptz NULL
);

CREATE TABLE IF NOT EXISTS video_sounds (
  video_id uuid PRIMARY KEY REFERENCES videos(id) ON DELETE CASCADE,
  sound_id uuid NOT NULL REFERENCES sounds(id),
  start_ms integer NOT NULL DEFAULT 0 CHECK (start_ms >= 0),
  end_ms integer NOT NULL CHECK (end_ms > start_ms),
  original_volume smallint NOT NULL CHECK (original_volume BETWEEN 0 AND 100),
  sound_volume smallint NOT NULL CHECK (sound_volume BETWEEN 0 AND 100),
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS sound_favorites (
  user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  sound_id uuid NOT NULL REFERENCES sounds(id) ON DELETE CASCADE,
  created_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, sound_id)
);

CREATE INDEX IF NOT EXISTS sound_favorites_user_created_idx
  ON sound_favorites (user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS sound_copyright_checks (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  sound_id uuid NULL REFERENCES sounds(id) ON DELETE SET NULL,
  video_id uuid NOT NULL REFERENCES videos(id) ON DELETE CASCADE,
  engine text NOT NULL DEFAULT 'fingerprint',
  vendor text NOT NULL,
  vendor_job_id text NULL,
  result text NOT NULL CHECK (result IN ('pending','clear','match','error')),
  matched_title text NULL,
  matched_artist text NULL,
  confidence numeric NULL,
  fingerprint text NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  finished_at timestamptz NULL
);

CREATE INDEX IF NOT EXISTS sound_copyright_checks_video_idx
  ON sound_copyright_checks (video_id, created_at DESC);

CREATE TABLE IF NOT EXISTS caption_tracks (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  video_id uuid NOT NULL REFERENCES videos(id) ON DELETE CASCADE,
  locale text NOT NULL,
  source text NOT NULL CHECK (source IN ('transcribe','creator','translated')),
  status text NOT NULL CHECK (status IN ('queued','ready','failed')),
  vtt_s3_key text NULL,
  transcribe_job_name text NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (video_id, locale, source)
);

CREATE TABLE IF NOT EXISTS caption_cues (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  track_id uuid NOT NULL REFERENCES caption_tracks(id) ON DELETE CASCADE,
  start_ms integer NOT NULL CHECK (start_ms >= 0),
  end_ms integer NOT NULL CHECK (end_ms > start_ms),
  body text NOT NULL,
  position integer NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS caption_cues_track_pos_idx ON caption_cues (track_id, position);

CREATE TABLE IF NOT EXISTS video_assets (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  video_id uuid NOT NULL REFERENCES videos(id) ON DELETE CASCADE,
  kind text NOT NULL CHECK (kind IN (
    'original','hls_master','hls_360','hls_540','hls_720','hls_1080',
    'dash_manifest','dash_360','dash_540','dash_720','dash_1080',
    'mp4_download','preview_webp','cover','audio_wav','audio_aac','captions_vtt'
  )),
  s3_key text NOT NULL,
  cloudfront_path text NOT NULL,
  bitrate_kbps integer NULL,
  width integer NULL,
  height integer NULL,
  ready_at timestamptz NULL,
  UNIQUE (video_id, kind)
);

CREATE TABLE IF NOT EXISTS upload_sessions (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  video_id uuid NOT NULL REFERENCES videos(id) ON DELETE CASCADE,
  user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  source text NOT NULL CHECK (source IN ('in_app','import')),
  protocol text NOT NULL CHECK (protocol IN ('single_put','multipart')),
  s3_bucket text NOT NULL,
  s3_key text NOT NULL,
  s3_upload_id text NULL,
  part_size_bytes integer NOT NULL DEFAULT 8388608,
  bytes_expected bigint NOT NULL CHECK (bytes_expected > 0 AND bytes_expected <= 8589934592),
  bytes_received bigint NOT NULL DEFAULT 0,
  duration_ms_claimed integer NOT NULL,
  checksum_sha256 text NULL,
  mime_type text NOT NULL,
  filename text NOT NULL,
  status text NOT NULL CHECK (status IN ('issued','uploading','paused','uploaded','processing','completed','failed','aborted','expired')),
  expires_at timestamptz NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  CHECK (source <> 'in_app' OR duration_ms_claimed <= 480000),
  CHECK (source <> 'import' OR duration_ms_claimed <= 3600000)
);

CREATE INDEX IF NOT EXISTS upload_sessions_user_status_idx ON upload_sessions (user_id, status);
CREATE INDEX IF NOT EXISTS upload_sessions_expires_idx
  ON upload_sessions (expires_at)
  WHERE status IN ('issued','uploading','paused');

CREATE TABLE IF NOT EXISTS upload_parts (
  upload_session_id uuid NOT NULL REFERENCES upload_sessions(id) ON DELETE CASCADE,
  part_number integer NOT NULL CHECK (part_number >= 1),
  etag text NULL,
  byte_size integer NULL,
  status text NOT NULL CHECK (status IN ('pending','uploaded','failed')),
  updated_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (upload_session_id, part_number)
);

CREATE TABLE IF NOT EXISTS upload_jobs (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  upload_session_id uuid NOT NULL REFERENCES upload_sessions(id) ON DELETE CASCADE,
  video_id uuid NOT NULL REFERENCES videos(id) ON DELETE CASCADE,
  user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  s3_key_original text NOT NULL,
  bytes_expected bigint NOT NULL,
  bytes_received bigint NOT NULL DEFAULT 0,
  status text NOT NULL CHECK (status IN ('issued','uploaded','processing','completed','failed','aborted')),
  mediaconvert_job_id text NULL,
  rekognition_job_id text NULL,
  transcribe_job_name text NULL,
  processing_progress_pct integer NOT NULL DEFAULT 0 CHECK (processing_progress_pct BETWEEN 0 AND 100),
  error_code text NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS upload_jobs_mediaconvert_idx
  ON upload_jobs (mediaconvert_job_id)
  WHERE mediaconvert_job_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS upload_jobs_video_idx ON upload_jobs (video_id);

CREATE TABLE IF NOT EXISTS processing_notifications (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  video_id uuid NOT NULL REFERENCES videos(id) ON DELETE CASCADE,
  kind text NOT NULL CHECK (kind IN ('ready','failed','blocked')),
  delivered_at timestamptz NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS processing_notifications_user_idx
  ON processing_notifications (user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS media_idempotency (
  user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  idempotency_key text NOT NULL,
  route text NOT NULL,
  request_hash text NOT NULL,
  response_json jsonb NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, idempotency_key, route)
);

CREATE TABLE IF NOT EXISTS media_rate_events (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  bucket text NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS media_rate_events_user_bucket_idx
  ON media_rate_events (user_id, bucket, created_at DESC);
`;
