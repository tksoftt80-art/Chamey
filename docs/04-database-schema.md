# 04 — Schema bazei de date (Aurora PostgreSQL)

Schema logică pentru Chamey. Motor: **Amazon Aurora PostgreSQL 16+**. Extensii: `pgcrypto` (UUID), `citext`, `pg_trgm` (căutare username/hashtag). Identificatori: `uuid` generate cu `gen_random_uuid()`. Timp: `timestamptz`, UTC.

Convenții:

- `id uuid PK`
- `created_at timestamptz NOT NULL DEFAULT now()`
- `updated_at timestamptz NOT NULL DEFAULT now()`
- Soft delete unde e nevoie de audit: `deleted_at timestamptz NULL`
- Bani virtuali și puncte: **ledger append-only**; soldul este derivat sau ținut într-un snapshot actualizat în aceeași tranzacție SQL
- PII: email, telefon, dată naștere — acces restrâns, criptare la rest prin Aurora + KMS; câmpurile foarte sensibile (KYC) stau în bucket S3 separat, în DB doar pointeri

---

## 1. Diagramă ER (nucleu)

```mermaid
erDiagram
  users ||--|| profiles : has
  users ||--o{ user_sessions : opens
  users ||--o{ devices : owns
  users ||--o{ videos : publishes
  users ||--o{ follows : follower
  users ||--o{ follows : followee
  users ||--o{ blocks : blocker
  videos ||--o{ video_assets : has
  videos ||--o{ comments : has
  videos ||--o{ video_likes : liked
  videos ||--o{ video_bookmarks : saved
  comments ||--o{ comments : replies
  users ||--o{ dm_threads : participates
  dm_threads ||--o{ dm_messages : contains
  users ||--o{ notifications : receives
  users ||--o{ live_sessions : hosts
  live_sessions ||--o{ live_chat_messages : has
  live_sessions ||--o{ gift_events : receives
  users ||--|| wallet_accounts : coins
  users ||--|| wallet_accounts : diamonds
  wallet_accounts ||--o{ ledger_entries : posts
  users ||--|| points_accounts : has
  points_accounts ||--o{ points_ledger : posts
  videos ||--o{ moderation_jobs : scanned
  users ||--o{ reports : files
  reports ||--o{ moderation_cases : opens
  users ||--o{ sanctions : receives
  users ||--o{ consent_events : grants
  users ||--o{ privacy_requests : submits
  users ||--o{ follower_transfers : source
  follower_transfers ||--o{ follower_transfer_items : notifies
  country_policies ||--o{ users : governs
  users ||--o{ upload_sessions : starts
  upload_sessions ||--o{ upload_parts : has
  users ||--o{ kyc_cases : verifies
  users ||--o{ tax_profiles : files
  users ||--o{ sanctions_screenings : screened
  users ||--o{ aml_cases : reviewed
```

Diagramele pe domenii urmează în secțiunile respective. Din cauza numărului de tabele, diagrama de mai sus este nucleul; tabelele auxiliare sunt descrise textual.

---

## 2. Identitate și conturi

### `users`

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| id | uuid | PK |
| cognito_sub | text | UNIQUE NOT NULL |
| email | citext | UNIQUE NOT NULL |
| email_verified_at | timestamptz | NULL |
| phone_e164 | text | UNIQUE NULL |
| phone_verified_at | timestamptz | NULL |
| mfa_enabled | boolean | NOT NULL DEFAULT false |
| allow_sound_reuse | boolean | NOT NULL DEFAULT true |
| withdraw_pin_hash | text | NULL |
| withdraw_pin_failed_count | integer | NOT NULL DEFAULT 0 |
| withdraw_pin_locked_until | timestamptz | NULL |
| follower_transfer_last_started_at | timestamptz | NULL |
| password_changed_at | timestamptz | NULL |
| status | text | NOT NULL CHECK in (`pending_verification`,`active`,`deactivated`,`pending_deletion`,`deleted`,`banned`) |
| role | text | NOT NULL DEFAULT `user` CHECK in (`user`,`moderator`,`admin`) |
| locale | text | NOT NULL DEFAULT `en` |
| timezone | text | NOT NULL DEFAULT `UTC` |
| birth_date | date | NOT NULL |
| age_band | text | NOT NULL CHECK in (`teen`,`adult`) |
| declared_country | char(2) | NOT NULL |
| play_country | char(2) | NULL |
| last_seen_country | char(2) | NULL |
| policy_country | char(2) | NOT NULL FK country_policies(country_code) |
| privacy_regime | text | NOT NULL |
| last_login_at | timestamptz | NULL |
| deletion_requested_at | timestamptz | NULL |
| deletion_scheduled_at | timestamptz | NULL |
| created_at / updated_at | timestamptz | NOT NULL |

Indexuri: `users_status_idx (status)`, `users_created_at_idx (created_at)`.

### `profiles`

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| user_id | uuid | PK, FK users(id) ON DELETE CASCADE |
| username | citext | UNIQUE NOT NULL |
| username_changed_at | timestamptz | NULL |
| display_name | text | NOT NULL |
| first_name | text | NOT NULL |
| last_name | text | NOT NULL |
| bio | varchar(160) | NOT NULL DEFAULT '' |
| website_url | text | NULL |
| avatar_asset_id | uuid | NULL FK media_assets(id) |
| is_private | boolean | NOT NULL DEFAULT false |
| is_verified_badge | boolean | NOT NULL DEFAULT false |
| follower_count | integer | NOT NULL DEFAULT 0 CHECK >= 0 |
| following_count | integer | NOT NULL DEFAULT 0 CHECK >= 0 |
| like_count | bigint | NOT NULL DEFAULT 0 CHECK >= 0 |
| video_count | integer | NOT NULL DEFAULT 0 CHECK >= 0 |
| created_at / updated_at | timestamptz | NOT NULL |

Indexuri: `profiles_username_trgm` GIN (`username gin_trgm_ops`), `profiles_display_name_trgm` GIN.

Contoarele sunt denormalizate și actualizate tranzacțional; un job de reconciliere rulează zilnic.

### `username_history`

`id`, `user_id FK`, `old_username citext`, `new_username citext`, `changed_at`.  
Index: `old_username` pentru redirect 30 zile.

### `user_sessions`

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| id | uuid | PK |
| user_id | uuid | FK users NOT NULL |
| refresh_token_hash | text | NOT NULL |
| device_id | uuid | FK devices NULL |
| ip_inet | inet | NULL |
| user_agent | text | NULL |
| approx_city | text | NULL |
| created_at | timestamptz | NOT NULL |
| last_seen_at | timestamptz | NOT NULL |
| expires_at | timestamptz | NOT NULL |
| revoked_at | timestamptz | NULL |
| revoke_reason | text | NULL |

Indexuri: `(user_id, revoked_at)`, `(expires_at)`.

### `devices`

`id`, `user_id FK`, `platform` CHECK `android`, `model`, `os_version`, `app_version`, `push_token_id NULL`, `trusted_at`, `last_seen_at`, `created_at`.  
UNIQUE `(user_id, id)`.

### `device_push_tokens`

`id`, `user_id FK`, `device_id FK`, `fcm_token text UNIQUE`, `enabled boolean`, `updated_at`.

### `auth_events`

Append-only: `id`, `user_id NULL`, `email_attempt citext NULL`, `event_type` (`login_success`,`login_failure`,`logout`,`password_reset`,`email_changed`,`mfa_challenge`), `ip_inet`, `user_agent`, `created_at`.  
Partiționare: RANGE lunar pe `created_at`. Retenție 18 luni, apoi agregare.

### `email_verifications` / `password_resets`

`id`, `user_id`, `code_hash`, `expires_at`, `consumed_at`, `attempt_count`, `created_at`.

---

## 3. Social graph

### `follows`

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| follower_id | uuid | FK users |
| followee_id | uuid | FK users |
| status | text | CHECK in (`active`,`requested`) |
| created_at | timestamptz | NOT NULL |
| accepted_at | timestamptz | NULL |
| source | text | CHECK in (`profile`,`feed`,`search`,`transfer`,`onboarding`,`other`) |
| transfer_item_id | uuid | NULL FK follower_transfer_items(id) |

PK `(follower_id, followee_id)`. CHECK `follower_id <> followee_id`.  
Indexuri: `(followee_id, status, created_at DESC)`, `(follower_id, status, created_at DESC)`.

### `blocks`

PK `(blocker_id, blocked_id)`, `created_at`. CHECK distinct.  
La insert: șterge follow în ambele sensuri, închide DM.

### `mutes`

PK `(muter_id, muted_id)`, `created_at`.

### `follow_requests`

Poate fi acoperit de `follows.status = requested`. Păstrăm `follows` ca sursă unică.

---

## 4. Media și clipuri

### `media_assets`

Fișiere generice (avatar, copertă, imagine DM, document KYC pointer).

`id`, `owner_user_id FK`, `kind` (`avatar`,`cover`,`dm_image`,`kyc`,`live_cover`,`other`), `s3_bucket`, `s3_key`, `mime_type`, `byte_size`, `width`, `height`, `checksum_sha256`, `rekognition_status`, `created_at`, `deleted_at`.

### `sounds`

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| id | uuid | PK |
| origin_video_id | uuid | FK videos NULL |
| artist_user_id | uuid | FK users NULL |
| title | text | NOT NULL |
| duration_ms | integer | NOT NULL CHECK > 0 |
| audio_s3_key | text | NOT NULL |
| preview_s3_key | text | NULL |
| waveform_s3_key | text | NULL |
| usage_count | integer | NOT NULL DEFAULT 0 |
| reuse_allowed | boolean | NOT NULL DEFAULT true |
| status | text | CHECK in (`processing`,`active`,`reuse_disabled`,`blocked`,`copyright_blocked`,`deleted`) |
| copyright_state | text | CHECK in (`pending`,`clear`,`match`,`licensed`,`blocked`) |
| created_at / updated_at | timestamptz | NOT NULL |

Index: `(artist_user_id, created_at DESC)`, `(status, usage_count DESC)`.

### `sound_assets`

`id`, `sound_id FK`, `kind` (`full_aac`,`preview_aac`,`waveform_json`), `s3_key`, `cloudfront_path`, `ready_at`.

### `video_sounds`

Legătura clip ↔ sunet, inclusiv fragment și volume.

`video_id PK FK`, `sound_id FK`, `start_ms`, `end_ms`, `original_volume smallint CHECK 0–100`, `sound_volume smallint CHECK 0–100`, `created_at`.  
CHECK `start_ms < end_ms`.

### `sound_favorites`

PK `(user_id, sound_id)`, `created_at`. Index `(user_id, created_at DESC)`.

### `sound_reports`

`id`, `reporter_id FK`, `sound_id FK`, `reason_code` (`copyright`,`abuse`,`other`), `details`, `status`, `created_at`.

### `sound_copyright_checks`

`id`, `sound_id NULL`, `video_id FK`, `engine` (`fingerprint`), `vendor`, `vendor_job_id`, `result` (`pending`,`clear`,`match`,`error`), `matched_title`, `matched_artist`, `confidence`, `created_at`, `finished_at`.

### `sound_moderation_actions`

`id`, `sound_id FK`, `actor_id FK`, `action` (`allow`,`disable_reuse`,`block_global`,`mute_existing`,`restrict_existing`,`restore`), `reason`, `created_at`.  
Append-only audit.

### `remix_links`

`id`, `child_video_id UNIQUE FK`, `parent_video_id FK`, `kind` (`mirror`,`quote`,`video_reply`), `quote_start_ms NULL`, `quote_end_ms NULL`, `created_at`.  
CHECK: `kind = quote` ⇒ fragment ≤ 5000 ms.

### `day_posts`

`id`, `author_id FK`, `kind` (`photo`,`video`,`text`), `media_asset_id NULL`, `body NULL`, `audience` (`public`,`followers`,`close_circle`), `expires_at`, `saved_to_memories boolean`, `created_at`.  
Index `(author_id, expires_at)`.

### `day_views`

PK `(day_post_id, viewer_id)`, `viewed_at`.

### `frame_posts`

`video_id PK FK`, `frame_count CHECK 1–20`, `sound_id NULL`.

### `frame_items`

PK `(video_id, position)`, `media_asset_id FK`, `alt_text`.

### `caption_tracks`

`id`, `video_id FK`, `locale`, `source` (`transcribe`,`creator`,`translated`), `status` (`queued`,`ready`,`failed`), `created_at`.

### `caption_cues`

`id`, `track_id FK`, `start_ms`, `end_ms`, `body`, `position`.

### `lens_catalog`

`id`, `code`, `kind` (`filter`,`effect`,`background`,`adjust`), `min_app_version`, `active`.

### `video_lenses`

PK `(video_id, lens_id)`, `params jsonb`.

### `reposts`

PK `(user_id, video_id)`, `comment varchar(200)`, `created_at`.

### `series`

`id`, `creator_id FK`, `title`, `visibility`, `created_at`.

### `series_items`

PK `(series_id, video_id)`, `position`.

### `shop_merchants`

`id`, `owner_user_id FK`, `country_code`, `status`, `created_at`.

### `shop_products`

`id`, `merchant_id FK`, `title`, `price_micros`, `currency`, `stock`, `status`.

### `shop_tags`

`id`, `product_id FK`, `target_type` (`video`,`live`,`frames`), `target_id`.

### `shop_orders`

`id`, `buyer_id`, `merchant_id`, `status`, `total_micros`, `tax_micros`, `country_code`, `created_at`.

### `ad_campaigns`

`id`, `advertiser_id`, `kind` (`boost`,`ads`), `status`, `budget_micros`, `starts_at`, `ends_at`.

### `ad_creatives`

`id`, `campaign_id FK`, `video_id NULL`, `label` DEFAULT `sponsored`.

### `ad_impressions`

`id`, `campaign_id`, `user_id NULL`, `created_at`. Partiționat.

### `wellbeing_limits`

`user_id PK`, `daily_limit_min`, `updated_at`.

### `family_links`

`id`, `parent_user_id`, `teen_user_id`, `status`, `created_at`.

### `hashtags`

`id`, `tag citext UNIQUE`, `video_count`, `created_at`.  
GIN trgm pe `tag`.

### `videos`

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| id | uuid | PK |
| creator_id | uuid | FK users NOT NULL |
| status | text | CHECK in (`draft`,`uploading`,`processing`,`pending_moderation`,`published`,`rejected`,`scheduled`,`private`,`deleted`,`taken_down`) |
| visibility | text | CHECK in (`public`,`followers`,`private`) |
| caption | varchar(2200) | NOT NULL DEFAULT '' |
| sound_id | uuid | FK sounds NULL |
| allow_sound_reuse | boolean | NOT NULL DEFAULT true |
| original_audio_volume | smallint | NOT NULL DEFAULT 100 |
| cover_asset_id | uuid | FK media_assets NULL |
| duration_ms | integer | NULL CHECK (duration_ms IS NULL OR duration_ms <= 3600000) |
| source | text | NOT NULL DEFAULT `import` CHECK in (`in_app`,`import`) |
| width / height | integer | NULL |
| allow_comments | boolean | NOT NULL DEFAULT true |
| allow_duet | boolean | NOT NULL DEFAULT false |
| allow_mirror | boolean | NOT NULL DEFAULT false |
| allow_quote | boolean | NOT NULL DEFAULT false |
| allow_repost | boolean | NOT NULL DEFAULT true |
| media_kind | text | NOT NULL DEFAULT `video` CHECK in (`video`,`frames`,`day`) |
| allow_download | boolean | NOT NULL DEFAULT false |
| maturity | text | CHECK in (`general`,`teen`,`mature`) DEFAULT `general` |
| language | text | NULL |
| location_label | text | NULL |
| scheduled_at | timestamptz | NULL |
| published_at | timestamptz | NULL |
| view_count | bigint | NOT NULL DEFAULT 0 |
| like_count | integer | NOT NULL DEFAULT 0 |
| comment_count | integer | NOT NULL DEFAULT 0 |
| share_count | integer | NOT NULL DEFAULT 0 |
| bookmark_count | integer | NOT NULL DEFAULT 0 |
| moderation_state | text | CHECK in (`not_scanned`,`clean`,`flagged`,`blocked`) |
| created_at / updated_at / deleted_at | timestamptz | |

Indexuri:

- `(creator_id, status, published_at DESC)`
- `(status, published_at DESC)` WHERE published
- `(scheduled_at)` WHERE status = scheduled
- parțial pe `moderation_state` pentru coadă

### `video_assets`

Renditions: `id`, `video_id FK`, `kind` (`original`,`hls_master`,`hls_360`,`hls_540`,`hls_720`,`hls_1080`,`dash_manifest`,`dash_360`,`dash_540`,`dash_720`,`dash_1080`,`mp4_download`,`preview_webp`), `s3_key`, `cloudfront_path`, `bitrate_kbps`, `width`, `height`, `ready_at`.

### `video_hashtags`

PK `(video_id, hashtag_id)`.

### `video_mentions`

PK `(video_id, mentioned_user_id)`.

### `upload_sessions`

Sesiuni de upload reluabil.

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| id | uuid | PK |
| video_id | uuid | FK videos NOT NULL |
| user_id | uuid | FK users NOT NULL |
| source | text | CHECK in (`in_app`,`import`) |
| protocol | text | CHECK in (`single_put`,`multipart`) |
| s3_bucket | text | NOT NULL |
| s3_key | text | NOT NULL |
| s3_upload_id | text | NULL (multipart UploadId) |
| part_size_bytes | integer | NOT NULL DEFAULT 8388608 |
| bytes_expected | bigint | NOT NULL CHECK > 0 AND <= 8589934592 |
| bytes_received | bigint | NOT NULL DEFAULT 0 |
| duration_ms_claimed | integer | NOT NULL |
| checksum_sha256 | text | NULL |
| status | text | CHECK in (`issued`,`uploading`,`paused`,`uploaded`,`processing`,`completed`,`failed`,`aborted`,`expired`) |
| expires_at | timestamptz | NOT NULL |
| created_at / updated_at | timestamptz | NOT NULL |

CHECK: `source = in_app` ⇒ `duration_ms_claimed <= 480000`; `source = import` ⇒ `duration_ms_claimed <= 3600000`.  
Index: `(user_id, status)`, `(expires_at)` WHERE status in uploading/paused.

### `upload_parts`

`upload_session_id FK`, `part_number integer CHECK >= 1`, `etag text`, `byte_size integer`, `status` (`pending`,`uploaded`,`failed`), `updated_at`.  
PK `(upload_session_id, part_number)`.

### `upload_jobs`

`id`, `upload_session_id FK`, `video_id FK`, `user_id FK`, `s3_key_original`, `bytes_expected`, `bytes_received`, `status` (`issued`,`uploaded`,`processing`,`completed`,`failed`,`aborted`), `mediaconvert_job_id`, `rekognition_job_id`, `processing_progress_pct`, `error_code`, `created_at`, `updated_at`.

### `drafts`

`id`, `user_id FK`, `local_client_id`, `payload_json jsonb` (edit decisions, caption draft), `cover_asset_id`, `updated_at`, `deleted_at`.  
UNIQUE `(user_id, local_client_id)`.

### `scheduled_posts`

`id`, `video_id UNIQUE FK`, `creator_id FK`, `publish_at`, `timezone`, `status` (`scheduled`,`publishing`,`published`,`cancelled`,`failed`), `created_at`.

---

## 5. Interacțiuni și feed

### `video_likes`

PK `(user_id, video_id)`, `created_at`. Index `(video_id, created_at DESC)`.

### `video_bookmarks`

PK `(user_id, video_id)`, `created_at`. Index `(user_id, created_at DESC)`.

### `video_shares`

`id`, `user_id NULL`, `video_id FK`, `channel` (`copy`,`android_share`,`dm`,`external`), `created_at`.  
Nu e unic: un user poate share de mai multe ori. Partiționare lunară dacă volumul o cere.

### `comments`

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| id | uuid | PK |
| video_id | uuid | FK videos NOT NULL |
| author_id | uuid | FK users NOT NULL |
| parent_id | uuid | FK comments NULL |
| root_id | uuid | FK comments NULL |
| body | varchar(500) | NOT NULL |
| like_count | integer | NOT NULL DEFAULT 0 |
| reply_count | integer | NOT NULL DEFAULT 0 |
| is_pinned | boolean | NOT NULL DEFAULT false |
| status | text | CHECK in (`visible`,`hidden_filter`,`taken_down`,`deleted`) |
| created_at / deleted_at | timestamptz | |

CHECK: `parent_id` null ⇒ comentariu rădăcină; un singur nivel de reply în v1 (`root_id` = părintele rădăcină).  
Indexuri: `(video_id, created_at DESC)` WHERE parent_id IS NULL; `(root_id, created_at)`.

### `comment_likes`

PK `(user_id, comment_id)`, `created_at`.

### `watch_events`

Semnal brut pentru ranking. Volum mare.

`id bigserial`, `user_id NULL`, `anonymous_id NULL`, `video_id`, `session_id`, `started_at`, `watch_ms`, `completed boolean`, `rewatch_count`, `skipped boolean`, `source` (`for_you`,`following`,`profile`,`search`,`share`,`sound`,`hashtag`), `created_at`.

Partiționare: RANGE pe `created_at`, zilnic sau săptămânal. Retenție brută 90 zile; agregate păstrate mai mult.

### `feed_negative_signals`

`id`, `user_id FK`, `target_type` (`video`,`creator`,`hashtag`,`sound`), `target_id uuid`, `created_at`.  
UNIQUE `(user_id, target_type, target_id)`.

### `feed_impressions`

Opțional, eșantionat: `user_id`, `video_id`, `rank_position`, `model_version`, `created_at`. Partiționat.

### `user_interest_profiles`

`user_id PK`, `interests text[]`, `embedding_version`, `updated_at`. Embedding-ul propriu-zis poate sta în OpenSearch / feature store; aici metadatele.

### `search_history`

`id`, `user_id`, `query`, `created_at`. Retenție 90 zile sau până la ștergere.

---

## 6. Mesaje

### `dm_threads`

`id`, `user_low_id FK`, `user_high_id FK`, `status` (`active`,`request`,`blocked`,`closed`), `requested_by FK NULL`, `last_message_at`, `created_at`.  
UNIQUE `(user_low_id, user_high_id)` cu CHECK `user_low_id < user_high_id`.

### `dm_participants`

`thread_id FK`, `user_id FK`, `last_read_message_id NULL`, `last_read_at`, `muted boolean`, `deleted_for_user_at`.  
PK `(thread_id, user_id)`.

### `dm_messages`

`id`, `thread_id FK`, `sender_id FK`, `kind` (`text`,`video_share`,`image`,`system`), `body varchar(2000)`, `video_id NULL`, `media_asset_id NULL`, `status` (`sent`,`deleted`), `created_at`.  
Index `(thread_id, created_at DESC)`.  
Partiționare: HASH pe `thread_id` (16 partiții) când volumul depășește ~50M rânduri.

### `dm_message_receipts`

PK `(message_id, user_id)`, `delivered_at`, `read_at`.

---

## 7. Notificări

### `notifications`

`id`, `user_id FK`, `category`, `type`, `actor_user_id NULL`, `entity_type`, `entity_id`, `payload jsonb`, `read_at`, `created_at`.  
Index `(user_id, created_at DESC)`, `(user_id, read_at)` WHERE read_at IS NULL.  
Partiționare lunară pe `created_at`. Retenție 180 zile.

### `notification_preferences`

Un rând per user; coloane boolean pentru fiecare ID `notif.*` din settings, plus quiet hours. Alternativă: `user_settings jsonb` — vezi `user_settings`.

### `user_settings`

`user_id PK FK`, `settings jsonb NOT NULL`, `updated_at`.  
Cheile sunt ID-urile din `02-settings-spec.md` cu persistență server. Validare JSON Schema în Lambda.

---

## 8. LIVE

### `live_sessions`

`id`, `host_id FK`, `ivs_channel_arn`, `ivs_stream_key_ref` (Secrets Manager pointer, nu cheia în clar), `title varchar(80)`, `cover_asset_id`, `category`, `status` (`scheduled`,`live`,`ended`,`terminated`), `gifts_enabled`, `who_can_chat`, `slow_mode_seconds`, `started_at`, `ended_at`, `peak_viewers`, `unique_viewers`, `like_count`, `replay_video_id NULL`, `created_at`.

Index: `(status, started_at DESC)`, `(host_id, started_at DESC)`.

### `live_moderators`

PK `(live_session_id, user_id)`, `permissions text[]`, `created_at`.

### `live_saved_moderators`

PK `(host_id, moderator_id)`.

### `live_chat_messages`

`id`, `live_session_id FK`, `author_id FK`, `body varchar(200)`, `status`, `created_at`.  
Partiționare RANGE zilnică pe `created_at`. Retenție chat brut 30 zile, apoi doar mesajele raportate.

### `live_viewers`

Presence în Redis; snapshot periodic: `live_session_id`, `viewer_count`, `captured_at`.

### `gift_catalog`

`id`, `code UNIQUE`, `name_ro`, `name_en`, `coin_price integer CHECK > 0`, `diamond_yield integer CHECK >= 0`, `animation_key`, `is_active`, `sort_order`.

### `gift_events`

`id`, `live_session_id FK`, `sender_id FK`, `host_id FK`, `gift_id FK`, `quantity`, `coins_spent`, `diamonds_granted`, `ledger_entry_id FK`, `created_at`.  
Idempotency: UNIQUE `client_event_id`.

---

## 9. Portofel (ledger)

### `wallet_accounts`

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| id | uuid | PK |
| user_id | uuid | FK users |
| currency | text | CHECK in (`COIN`,`DIAMOND`) |
| balance | bigint | NOT NULL DEFAULT 0 CHECK >= 0 |
| hold_balance | bigint | NOT NULL DEFAULT 0 CHECK >= 0 |
| version | integer | NOT NULL DEFAULT 0 |
| updated_at | timestamptz | NOT NULL |

UNIQUE `(user_id, currency)`.  
`balance` se actualizează doar în aceeași tranzacție cu insert-ul în ledger. Optimistic lock pe `version`.

### `ledger_entries`

Append-only. Fără UPDATE/DELETE din aplicație.

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| id | uuid | PK |
| account_id | uuid | FK wallet_accounts NOT NULL |
| user_id | uuid | FK users NOT NULL |
| currency | text | NOT NULL |
| direction | text | CHECK in (`credit`,`debit`) |
| amount | bigint | CHECK > 0 |
| balance_after | bigint | NOT NULL |
| entry_type | text | CHECK in (`iap_purchase`,`gift_send`,`gift_receive`,`withdraw_hold`,`withdraw_paid`,`withdraw_release`,`refund`,`adjustment`,`chargeback`,`promo`) |
| reference_type | text | NOT NULL |
| reference_id | uuid | NOT NULL |
| idempotency_key | text | UNIQUE NOT NULL |
| metadata | jsonb | NOT NULL DEFAULT '{}' |
| created_at | timestamptz | NOT NULL |

Indexuri: `(user_id, created_at DESC)`, `(reference_type, reference_id)`.  
Partiționare: RANGE lunar pe `created_at`.

Regulă dublă înregistrare pentru cadouri:

1. Debit COIN la sender
2. Credit DIAMOND la host (conform `diamond_yield`)
3. Legătură prin `gift_events.id`

### `iap_purchases`

`id`, `user_id`, `platform` (`google_play`), `product_id`, `purchase_token_hash UNIQUE`, `order_id`, `coins_granted`, `price_micros`, `tax_amount_micros`, `tax_country char(2)`, `currency_fiat`, `status` (`pending`,`credited`,`refunded`,`chargeback`), `raw_payload jsonb`, `created_at`, `credited_at`.

### `coin_packages`

`id`, `product_id UNIQUE`, `coins`, `bonus_coins`, `reference_price_eur_micros`, `active`, `sort_order`.  
Seed: `coins_70` 70+0 / 0.99; `coins_350` 350+15 / 4.99; `coins_700` 700+50 / 9.99; `coins_1400` 1400+150 / 19.99; `coins_3500` 3500+500 / 49.99; `coins_7000` 7000+1200 / 99.99.  
Coins cumpărați: fără `expires_at`.

### `kyc_cases`

`id`, `user_id FK`, `level` (`basic`,`full`), `provider` DEFAULT `sumsub`, `provider_case_id`, `status` (`not_started`,`pending`,`approved`,`rejected`,`needs_more_info`), `country_code`, `reviewed_at`, `created_at`.  
Documentele nu stau în acest tabel.

### `tax_profiles`

`user_id PK FK`, `tax_residence char(2)`, `tin_token` (Secrets/KMS pointer, nu TIN în clar), `person_type` (`individual`,`entity`), `form_type`, `status` (`incomplete`,`submitted`,`verified`,`rejected`), `withholding_rate_bps`, `updated_at`.

### `payout_tax_reports`

`id`, `user_id`, `period`, `country_code`, `gross_fiat_micros`, `withheld_fiat_micros`, `net_fiat_micros`, `currency`, `status`, `created_at`.

### `payout_methods`

`id`, `user_id`, `type`, `provider` DEFAULT `stripe_connect`, `provider_account_id`, `provider_token`, `last4_or_mask`, `status`, `created_at`, `deleted_at`.

### `withdrawals`

`id`, `user_id`, `diamonds_amount`, `fiat_amount_micros`, `withheld_fiat_micros`, `net_fiat_micros`, `fiat_currency`, `policy_country`, `payout_method_id`, `status` (`submitted`,`in_review`,`aml_hold`,`sanctions_hold`,`approved`,`paid`,`rejected`,`cancelled`), `hold_ledger_id`, `paid_ledger_id`, `created_at`, `updated_at`.

### `diamond_rates`

`id`, `diamonds_per_unit`, `fiat_currency`, `fiat_micros_per_unit`, `effective_from`, `effective_to`.  
Seed lansare: **100 diamonds = 1,00 EUR** (`fiat_micros_per_unit = 10000` pentru 1 diamond).  
Gift split: **50% creator / 50% platformă**. 100 coins cheltuiți → 50 diamonds creator.

---

## 10. Puncte

### `points_accounts`

`user_id PK FK`, `balance bigint CHECK >= 0`, `lifetime_earned bigint`, `tier text`, `version int`, `updated_at`.

### `points_ledger`

`id`, `user_id`, `direction`, `amount CHECK > 0`, `balance_after`, `reason` (`daily_checkin`,`qualified_watch`,`publish`,`engagement`,`invite`,`redeem`,`expire`,`adjustment`,`abuse_clawback`), `reference_type`, `reference_id`, `idempotency_key UNIQUE`, `expires_at NULL`, `created_at`.  
Partiționare lunară.

### `points_rules`

`id`, `reason`, `amount`, `daily_cap`, `cooldown_seconds`, `active`, `metadata jsonb`.

### `rewards_catalog`

`id`, `code`, `title`, `cost_points`, `stock NULL`, `per_user_limit`, `active`, `payload jsonb`.

### `reward_redemptions`

`id`, `user_id`, `reward_id`, `points_ledger_id`, `status`, `created_at`.

### `abuse_flags`

`id`, `user_id`, `signal`, `score`, `details jsonb`, `created_at`, `resolved_at`.

---

## 11. Moderare

### `reports`

`id`, `reporter_id FK`, `target_type` (`video`,`comment`,`user`,`message`,`live`,`sound`,`live_chat`), `target_id uuid`, `reason_code`, `details varchar(500)`, `status` (`open`,`in_review`,`resolved`,`rejected`), `created_at`.  
Index `(target_type, target_id)`, `(status, created_at)`.  
UNIQUE parțial: un reporter, o țintă, fereastră 24h (enforced în aplicație + unique expression).

### `moderation_jobs`

`id`, `subject_type`, `subject_id`, `engine` (`rekognition_video`,`rekognition_image`,`text_filter`,`manual`), `status` (`queued`,`running`,`clean`,`flagged`,`failed`), `labels jsonb`, `score`, `created_at`, `finished_at`.

### `moderation_cases`

`id`, `subject_type`, `subject_id`, `priority`, `status` (`open`,`assigned`,`actioned`,`closed`), `assignee_id NULL`, `source` (`auto`,`report`,`appeal`), `created_at`, `updated_at`.

### `moderation_actions`

`id`, `case_id FK`, `actor_id FK`, `action` (`approve`,`hide`,`takedown`,`warn`,`restrict`,`ban`,`restore`), `notes`, `created_at`.

### `sanctions`

`id`, `user_id FK`, `case_id NULL`, `type` (`warn`,`comment_mute`,`upload_block`,`live_block`,`account_suspend`,`account_ban`), `starts_at`, `ends_at NULL`, `status` (`active`,`expired`,`lifted`), `created_at`.  
Index `(user_id, status)`.

### `appeals`

`id`, `sanction_id UNIQUE FK`, `user_id FK`, `body varchar(1000)`, `status` (`submitted`,`in_review`,`upheld`,`overturned`), `created_at`, `resolved_at`.

### `text_filter_terms`

`id`, `term`, `severity`, `locale`, `active`.

---

## 12. GDPR

### `legal_documents`

`id`, `doc_type` (`terms`,`privacy`,`community`,`cookies`,`kyc_notice`,`payout_notice`,`tax_notice`), `version`, `locale`, `country_code NULL`, `privacy_regime NULL`, `published_at`, `url`.  
UNIQUE `(doc_type, version, locale, country_code, privacy_regime)`.

### `consent_events`

Append-only.

`id`, `user_id NULL`, `anonymous_id NULL`, `category` (`necessary`,`functional`,`analytics`,`personalization`,`marketing`), `granted boolean`, `policy_version`, `source` (`banner`,`onboarding`,`settings`,`migration`), `ip_inet`, `user_agent`, `created_at`.

Index `(user_id, created_at DESC)`.

### `privacy_requests`

Înlocuiește `gdpr_requests` ca nume de domeniu; același rol pentru toate regimurile.

`id`, `user_id FK`, `regime`, `type` (`export`,`delete`,`restrict`,`rectify`,`opt_out_sale`), `status` (`received`,`in_progress`,`ready`,`completed`,`rejected`,`cancelled`), `due_at`, `completed_at`, `artifact_s3_key NULL`, `artifact_expires_at NULL`, `created_at`.

`gdpr_requests` poate rămâne view de compatibilitate peste `privacy_requests` WHERE regime in (`GDPR_EU`,`UK_GDPR`).

### `retention_holds`

`id`, `user_id`, `reason` (`legal`,`fraud`,`chargeback`,`moderation`), `starts_at`, `ends_at`, `created_at`.  
Blochează ștergerea fizică până la expirare, cu anonimizare unde legea permite.

### `minor_flags`

`user_id PK`, `age_band`, `guardian_email NULL`, `restricted_dm boolean`, `restricted_live boolean`, `restricted_wallet boolean` DEFAULT true, `updated_at`.

---

## 12b. Compliance pe țări, i18n, AML, sancțiuni

Detaliile de politică sunt în `09-country-compliance.md`.

### `country_policies`

`country_code char(2) PK`, `app_access`, `min_app_age`, `min_wallet_age`, `min_payout_age`, `min_live_host_age`, `privacy_regime`, `wallet_availability`, `payout_availability`, `kyc_required_for_payout`, `kyc_trigger_fiat_micros`, `payout_min_fiat_micros`, `payout_daily_max_fiat_micros`, `aml_iap_daily_micros`, `tax_vat_mode`, `withholding_required`, `legal_pack_id`, `version`, `effective_from`, `effective_to`.

### `country_policy_audit`

`id`, `country_code`, `actor_id`, `before jsonb`, `after jsonb`, `created_at`.

### `supported_locales`

`locale PK` (`en`,`ro`, …), `ui_enabled`, `legal_enabled`, `fallback_locale`, `updated_at`.

### `i18n_catalog_versions`

`id`, `locale`, `namespace` (`ui`,`notifications`,`emails`,`legal`), `version`, `checksum`, `published_at`.

### `notification_templates`

`id`, `type`, `locale`, `title`, `body`, `version`.  
UNIQUE `(type, locale, version)`.

### `aml_rules`

`id`, `code UNIQUE`, `country_code NULL`, `threshold jsonb`, `action`, `active`.

### `aml_alerts`

`id`, `user_id FK`, `rule_id FK`, `reference_type`, `reference_id`, `score`, `status` (`open`,`cleared`,`escalated`), `created_at`.

### `aml_cases`

`id`, `user_id FK`, `status` (`open`,`cleared`,`confirmed_risk`), `opened_at`, `closed_at`, `notes`.

### `sanctions_screenings`

`id`, `user_id FK`, `trigger` (`signup`,`kyc`,`payout_method`,`withdrawal`,`periodic`), `lists text[]` (`OFAC`,`EU`,`UN`,`UK`), `result` (`clear`,`possible_match`,`confirmed_match`,`sanctioned_country`,`error`), `vendor_ref`, `created_at`.

### `sanctions_matches`

`id`, `screening_id FK`, `list_name`, `matched_name`, `score`, `review_status`, `reviewed_by`, `reviewed_at`.

---

## 13. Transfer de urmăritori

### `follower_transfers`

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| id | uuid | PK |
| source_user_id | uuid | FK users NOT NULL |
| target_user_id | uuid | FK users NOT NULL |
| status | text | CHECK in (`draft`,`verifying`,`verified`,`notifying`,`active`,`completed`,`cancelled`,`expired`,`failed`) |
| reason | varchar(200) | NULL |
| source_verified_at | timestamptz | NULL |
| target_verified_at | timestamptz | NULL |
| source_verification_method | text | NULL |
| target_verification_method | text | NULL |
| notified_count | integer | NOT NULL DEFAULT 0 |
| accepted_count | integer | NOT NULL DEFAULT 0 |
| declined_count | integer | NOT NULL DEFAULT 0 |
| expired_count | integer | NOT NULL DEFAULT 0 |
| expires_at | timestamptz | NULL |  -- start + 14 zile
| cancelled_at | timestamptz | NULL |  -- permis cât status in verifying/verified/notifying/active și item pending |
| created_by_session_id | uuid | FK user_sessions |
| created_at / updated_at | timestamptz | |

CHECK `source_user_id <> target_user_id`.  
UNIQUE parțial: un singur transfer `active`/`notifying`/`verifying` per `source_user_id`.  
CHECK aplicație: `users.follower_transfer_last_started_at` nu mai vechi de 6 luni blochează un transfer nou.
Index: `(target_user_id, created_at DESC)`.

### `follower_transfer_verifications`

`id`, `transfer_id FK`, `side` (`source`,`target`), `user_id FK`, `method` (`password_reauth`,`email_otp`,`target_session_confirm`), `success boolean`, `ip_inet`, `created_at`.  
Audit pentru dovada proprietății.

### `follower_transfer_items`

Un rând per urmăritor eligibil.

| Coloană | Tip | Constrângeri |
| --- | --- | --- |
| id | uuid | PK |
| transfer_id | uuid | FK follower_transfers NOT NULL |
| follower_id | uuid | FK users NOT NULL |
| status | text | CHECK in (`pending`,`notified`,`accepted`,`declined`,`expired`,`cancelled`,`skipped`) |
| skip_reason | text | NULL |
| notification_id | uuid | NULL FK notifications |
| notified_at | timestamptz | NULL |
| decided_at | timestamptz | NULL |
| decision_ip | inet | NULL |
| follow_moved_at | timestamptz | NULL |
| created_at / updated_at | timestamptz | |

UNIQUE `(transfer_id, follower_id)`.  
Index `(follower_id, status)`, `(transfer_id, status)`.

### `follower_transfer_audit`

Append-only: `id`, `transfer_id`, `item_id NULL`, `actor_user_id NULL`, `event_type`, `payload jsonb`, `created_at`.

Evenimente: `created`, `source_verified`, `target_verified`, `fanout_started`, `item_notified`, `item_accepted`, `item_declined`, `item_expired`, `cancelled`, `completed`, `gdpr_export_included`.

Reguli de integritate:

1. `item_accepted` este singurul eveniment care poate crea follow către destinație și închide follow către sursă.
2. Mutarea rulează într-o tranzacție: lock item, verifică `pending/notified` și transfer `active`, update follows, update contoare, audit.
3. Anularea setează item-urile `pending/notified` la `cancelled`; item-urile `accepted` rămân, cu excepția politicii de undo din întrebările deschise.
4. La expirare, job-ul marchează `expired`; follow-ul rămâne la sursă.

---

## 14. Studio și analytics agregat

### `creator_daily_stats`

PK `(creator_id, day)`, `views`, `watch_ms`, `likes`, `comments`, `shares`, `follows`, `profile_views`.

### `video_daily_stats`

PK `(video_id, day)`, aceleași metrici + `completion_rate`.

### `live_session_stats`

`live_session_id PK`, metrici finale, `diamonds_earned`.

Agregatele se construiesc din evenimente (watch, like) prin job-uri; nu se citesc tabelele brute în Studio.

---

## 15. Suport și sistem

### `support_tickets`

`id`, `user_id NULL`, `category`, `body`, `request_id`, `status`, `created_at`.

### `idempotency_keys`

`key text PK`, `user_id`, `request_hash`, `response_code`, `response_body jsonb`, `created_at`, `expires_at`.

### `outbox_events`

Transactional outbox: `id`, `topic`, `payload jsonb`, `created_at`, `published_at NULL`.  
Lambda/worker publică în EventBridge.

### `schema_migrations`

Gestionat de unealta de migrare aleasă în Etapa 1.

---

## 16. Relații FK — rezumat

- Toate `*_id` de utilizator → `users.id`
- Conținut → `videos.id` / `comments.id` / `live_sessions.id`
- Ledger → `wallet_accounts.id`
- Transfer items → `follower_transfers.id` + `users.id`
- ON DELETE: `RESTRICT` pe ledger, audit, consent, sanctions; `CASCADE` doar pe date auxiliare de profil după anonimizare controlată de job-ul GDPR, nu prin cascade oarbe

Ștergerea GDPR **nu** face `DELETE FROM users` imediat. Flux:

1. `status = pending_deletion`
2. după grație: anonimizare profil, ștergere PII, păstrare ledger cu `user_id` pseudonimizat dacă legea financiară o cere
3. `status = deleted`

---

## 17. Indexuri suplimentare de performanță

| Interogare | Index |
| --- | --- |
| Feed Following | `follows(follower_id, status)` + `videos(creator_id, published_at DESC)` |
| Profil grid | `videos(creator_id, published_at DESC)` WHERE published/private după viewer |
| Inbox DM | `dm_participants(user_id)` + `dm_threads(last_message_at DESC)` |
| Notificări unread | parțial pe `notifications(user_id)` WHERE `read_at IS NULL` |
| Coadă moderare | `moderation_cases(status, priority, created_at)` |
| Căutare username | GIN trgm |
| Hashtag page | `video_hashtags(hashtag_id)` + `videos(published_at)` |
| Transfer fan-out | `follows(followee_id)` WHERE active |

---

## 18. Partiționare și scalare

| Tabel | Strategie | Când |
| --- | --- | --- |
| `watch_events` | RANGE zilnic/săptămânal pe `created_at` | din prima zi de producție |
| `feed_impressions` | RANGE săptămânal | când ranking-ul loghează impresii |
| `notifications` | RANGE lunar | > 10M rânduri |
| `auth_events` | RANGE lunar | din producție |
| `ledger_entries` | RANGE lunar | din producție (audit + volum) |
| `points_ledger` | RANGE lunar | din producție |
| `live_chat_messages` | RANGE zilnic | de la lansarea LIVE |
| `dm_messages` | HASH 16 pe `thread_id` | > 50M rânduri |
| `video_shares` | RANGE lunar | opțional |

Scalare Aurora:

- MVP: Aurora Serverless v2, 0.5–4 ACU, 1 writer
- 10k MAU: min 2 ACU, 1 reader pentru feed/profil
- 100k MAU: min 4–8 ACU, 2 read replicas, RDS Proxy, separare read/write în Lambda
- Contoarele fierbinți (`videos.view_count`) se incrementează în Redis și se flush-uiesc periodic, cu reconciliere
- Presence LIVE și typing DM: Redis, nu PostgreSQL

Nu se folosește DynamoDB ca sursă de adevăr pentru relații, ledger sau GDPR. Redis este cache/presence. OpenSearch este index de căutare, reconstruit din Aurora.

---

## 19. Securitate date

- RLS nu este obligatoriu dacă tot accesul trece prin Lambda cu rol DB least-privilege; dacă se introduce acces SQL secundar, RLS pe `user_id`.
- Roluri DB: `chamey_app_rw`, `chamey_app_ro`, `chamey_migrator`, `chamey_audit_ro`.
- Backup Aurora: 7–35 zile; snapshot înainte de migrări.
- Criptare KMS customer managed key pentru cluster, S3 media, export GDPR.
- Exporturile GDPR stau în bucket privat, URL pre-signed 15 minute, obiect șters după 7 zile.

---

## 20. Seed minim

- `gift_catalog`: 8–12 cadouri
- `coin_packages`: 4–6 pachete Google Play
- `points_rules`: check-in, watch, publish
- `legal_documents`: versiuni placeholder până la textele juridice, pe `en`/`ro` și regimuri
- `text_filter_terms`: listă inițială RO/EN
- `supported_locales`: `en`, `ro`
- `country_policies`: seed din `09-country-compliance.md`
- `coin_packages` și `diamond_rates`: valorile de lansare de mai sus
- `sounds`: niciun catalog muzical licențiat în v1
- `aml_rules`: regulile implicite
- categorii interese și LIVE

Seed-ul se face în Etapa 1+, nu în Etapa 0.
