# 05 — Specificația API

API-ul Chamey este expus prin **Amazon API Gateway**:

- **REST** (`https://api.<domeniu-confirmat>/v1`) — Lambda, JSON. Domeniul final este **[DESCHIS]**; până atunci exemplele folosesc `api.chamey.example`.
- **WebSocket** (`wss://realtime.<domeniu-confirmat>`) — LIVE chat, DM typing/delivery, presence

Autentificare: **Amazon Cognito User Pool**. Clientul trimite `Authorization: Bearer <access_token>`. Lambda validează JWT (issuer, audience, `token_use=access`, expirare) și mapează `sub` → `users.id`.

Acest document este contractul de produs. Path-urile și câmpurile sunt stabile pentru Etapa 1; implementarea poate adăuga câmpuri noi, fără a le rupe pe cele existente.

---

## 1. Convenții

### 1.1 Headere

| Header | Rol |
| --- | --- |
| `Authorization` | Bearer access token; absent pe rutele publice |
| `X-Request-Id` | UUID client; serverul îl generează dacă lipsește și îl întoarce |
| `Idempotency-Key` | obligatoriu pe POST care creează bani, cadouri, upload complete, transfer, withdrawal |
| `Accept-Language` | `en` / `ro` la lansare; alte locale din `supported_locales`. Fallback `en` |
| `X-Policy-Country` | opțional; serverul recalculează `policy_country`, nu se încrede orbește în client |
| `X-App-Version` | semver client |
| `X-Device-Id` | UUID dispozitiv |

### 1.2 Format răspuns

Succes singular:

```json
{
  "data": {},
  "meta": { "requestId": "7c9e6679-7425-40de-944b-e07fc1f90ae7" }
}
```

Succes listă (cursor):

```json
{
  "data": [],
  "page": {
    "nextCursor": "eyJ0IjoiMjAyNi0xMi0yNVQwMDowMDowMFoifQ",
    "hasMore": true,
    "limit": 20
  },
  "meta": { "requestId": "7c9e6679-7425-40de-944b-e07fc1f90ae7" }
}
```

### 1.3 Paginare

- Cursor opac, nu offset, pentru feed, comentarii, notificări, DM, ledger.
- `limit` implicit 20, maxim 50 (feed maxim 10 clipuri / pagină).
- Sortare implicită: newest first, cu excepția feed-ului For You (ordine de ranking).

### 1.4 Erori

```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Username-ul este deja folosit.",
    "details": [{ "field": "username", "issue": "taken" }],
    "requestId": "7c9e6679-7425-40de-944b-e07fc1f90ae7"
  }
}
```

| HTTP | code | Când |
| --- | --- | --- |
| 400 | `VALIDATION_ERROR` | câmpuri invalide |
| 401 | `UNAUTHENTICATED` | token lipsă/invalid |
| 403 | `FORBIDDEN` | autentificat, fără drept (privat, blocat, sancțiune, email neverificat) |
| 404 | `NOT_FOUND` | resursă inexistentă sau invizibilă |
| 409 | `CONFLICT` | stare incompatibilă (transfer deja activ, username cooldown) |
| 409 | `IDEMPOTENCY_CONFLICT` | aceeași cheie, body diferit |
| 422 | `BUSINESS_RULE` | sold insuficient, neeligibil LIVE, vârstă, țară fără payout, KYC/AML/sancțiuni |
| 429 | `RATE_LIMITED` | prea multe cereri; header `Retry-After` |
| 500 | `INTERNAL` | eroare neașteptată |
| 503 | `UNAVAILABLE` | mentenanță / dependență down |

Mesajele `message` sunt localizate. Clientul decide UI după `code` + `details`.

### 1.5 Rate limiting

WAF + API Gateway usage plans + contoare Redis per user/IP.

| Grup | Limită orientativă |
| --- | --- |
| Auth (login, signup, reset) | 10 / 15 min / IP |
| OTP verify | 5 încercări / cod |
| Feed GET | 60 / min / user |
| Like / follow | 60 / min / user |
| Comment / DM | 20 / min / user |
| Upload init | 10 / oră / user |
| Report | 20 / oră / user |
| Gift send | 30 / min / user |
| Search | 30 / min / user |
| GDPR export | 1 cerere activă |
| Follower transfer start | 1 activ / sursă; 3 / 30 zile |

### 1.6 Idempotency

Pentru POST-urile marcate, serverul stochează `Idempotency-Key` 24 h. Replay cu același body întoarce același răspuns. Replay cu body diferit → 409.

### 1.7 Versionare

Prefix `/v1`. Breaking changes → `/v2`. Câmpurile noi sunt aditive.

### 1.8 Guest

Rutele publice: feed For You limitat, profil public, video public, search limitat, legal. Header fără token. Rate limit mai strict pe IP.

---

## 2. Autentificare și conturi

Cognito gestionează parolele. Chamey expune un strat subțire care creează `users`/`profiles` și aplică regulile de produs.

### POST `/v1/auth/signup`

Public.

Request:

```json
{
  "email": "ana@example.com",
  "password": "ParolaLunga1",
  "firstName": "Ana",
  "lastName": "Pop",
  "username": "ana.pop",
  "birthDate": "1998-04-12",
  "declaredCountry": "RO",
  "locale": "ro",
  "acceptedTermsVersion": "2026-12-01",
  "marketingOptIn": false
}
```

Response `201`:

```json
{
  "data": {
    "userId": "0f1c2a3e-1111-2222-3333-444455556666",
    "emailVerificationRequired": true
  }
}
```

Erori: `VALIDATION_ERROR`, `CONFLICT` (email/username), `BUSINESS_RULE` (vârstă sub `min_app_age` pe țară, țară `blocked`).

### GET `/v1/compliance/policy?country=RO`

Public. Întoarce praguri de vârstă, regim privacy, disponibilitate wallet/payout, locale legale.

### GET `/v1/i18n/catalog?locale=ro&namespace=ui`

Catalog versionat. 404 dacă locale nu e enabled; clientul cade pe `en`.

### POST `/v1/auth/verify-email`

```json
{ "email": "ana@example.com", "code": "123456" }
```

### POST `/v1/auth/resend-verification`

```json
{ "email": "ana@example.com" }
```

Răspuns generic 200.

### POST `/v1/auth/login`

```json
{ "login": "ana.pop", "password": "ParolaLunga1", "deviceId": "..." }
```

Response:

```json
{
  "data": {
    "accessToken": "...",
    "refreshToken": "...",
    "expiresIn": 3600,
    "user": { "id": "...", "username": "ana.pop", "emailVerified": true }
  }
}
```

Dacă email neverificat: 403 `EMAIL_NOT_VERIFIED`. MFA pe cont e opțional; MFA e obligatoriu la retragere.

### POST `/v1/auth/refresh`

```json
{ "refreshToken": "..." }
```

### POST `/v1/auth/logout`

Revocă sesiunea curentă.

### POST `/v1/auth/forgot-password`

```json
{ "email": "ana@example.com" }
```

Mereu 200 generic.

### POST `/v1/auth/reset-password`

```json
{ "email": "ana@example.com", "code": "123456", "newPassword": "AltaParola2" }
```

Invalidează toate sesiunile.

### GET `/v1/me`

Profilul propriu complet + flags (sancțiuni, minor, wallet summary).

### PATCH `/v1/me/profile`

```json
{
  "displayName": "Ana P.",
  "bio": "Clipuri din Cluj",
  "websiteUrl": "https://example.com",
  "avatarAssetId": "..."
}
```

### POST `/v1/me/username`

```json
{ "username": "ana.clips" }
```

### GET `/v1/me/sessions`

### DELETE `/v1/me/sessions/{sessionId}`

### POST `/v1/me/sessions/revoke-others`

### POST `/v1/me/password`

```json
{ "currentPassword": "...", "newPassword": "...", "revokeOthers": true }
```

### POST `/v1/me/email/change`

### POST `/v1/me/email/confirm`

### GET `/v1/users/{username}`

Profil public. 404 dacă blocat sau inexistent (același răspuns, ca să nu enumerăm).

### GET `/v1/users/{username}/videos?cursor=`

### GET `/v1/users/{username}/followers?cursor=`

### GET `/v1/users/{username}/following?cursor=`

Respectă `privacy.showFollowLists`.

### GET `/v1/me/settings`

### PATCH `/v1/me/settings`

```json
{
  "privacy.whoCanDm": "friends",
  "notif.likes": false
}
```

Doar chei server din inventar. Răspuns: settings complete.

---

## 3. Feed și descoperire

### GET `/v1/feed/for-you?cursor=&limit=6`

Auth opțional. Response: listă de `FeedItem`.

```json
{
  "data": [
    {
      "videoId": "...",
      "playback": {
        "hlsUrl": "https://cdn.example/v/.../master.m3u8",
        "dashUrl": "https://cdn.example/v/.../manifest.mpd",
        "coverUrl": "https://cdn.example/c/...jpg",
        "durationMs": 14200
      },
      "creator": { "id": "...", "username": "ana.pop", "avatarUrl": "...", "isFollowed": false },
      "caption": "Apus #cluj",
      "hashtags": ["cluj"],
      "sound": { "id": "...", "title": "original sound" },
      "stats": { "likes": 120, "comments": 8, "shares": 3, "bookmarks": 10, "views": 5400 },
      "viewer": { "liked": false, "bookmarked": false },
      "trackingToken": "opaque"
    }
  ],
  "page": { "nextCursor": "...", "hasMore": true, "limit": 6 }
}
```

### GET `/v1/feed/following?cursor=`

Auth obligatoriu.

### POST `/v1/feed/events`

Batch semnale.

```json
{
  "events": [
    {
      "type": "watch",
      "videoId": "...",
      "trackingToken": "opaque",
      "watchMs": 12000,
      "completed": true,
      "source": "for_you",
      "clientTs": "2026-12-25T00:10:00Z"
    }
  ]
}
```

Tipuri: `impression`, `watch`, `skip`, `not_interested`, `profile_open`.

### POST `/v1/feed/not-interested`

```json
{ "videoId": "...", "scope": "video" }
```

`scope`: `video` | `creator` | `hashtag` | `sound`.

### GET `/v1/search?q=&type=top&cursor=`

`type`: `top|users|videos|lives|hashtags|sounds`.

### GET `/v1/hashtags/{tag}`

### GET `/v1/hashtags/{tag}/videos?cursor=`

### GET `/v1/sounds/{soundId}`

Titlu, autor, durată, usage_count, preview URL, waveform URL, reuse_allowed, status, viewer.favorited.

### GET `/v1/sounds/{soundId}/videos?sort=popular|new&cursor=`

### POST `/v1/sounds/{soundId}/favorite`

### DELETE `/v1/sounds/{soundId}/favorite`

### GET `/v1/me/sounds/favorites?cursor=`

### GET `/v1/sounds/picker?tab=for_you|favorites|recent&q=`

### POST `/v1/sounds/{soundId}/report`

```json
{ "reasonCode": "copyright", "details": "melodie comercială" }
```

### POST `/v1/videos/{videoId}/sound`

Atașează / actualizează sunetul pe draft sau clip propriu.

```json
{
  "soundId": "...",
  "startMs": 1200,
  "endMs": 16200,
  "originalVolume": 20,
  "soundVolume": 100
}
```

422 dacă sunetul e blocked / reuse_disabled / copyright_blocked.

### PATCH `/v1/videos/{videoId}/sound-reuse`

```json
{ "allowSoundReuse": false }
```

### GET `/v1/videos/{videoId}/copyright-check`

Status fingerprint.

### POST `/v1/videos/{videoId}/copyright-appeal`

Contestație cu dovadă de licență / drepturi.

Admin (consolă internă, nu client public):

- `POST /internal/sounds/{soundId}/block` — block global + audit
- `POST /internal/sounds/{soundId}/mute-existing`
- `POST /internal/sounds/{soundId}/restore`

### GET `/v1/discover`

Secțiuni home Discover.

---

## 4. Upload și clipuri

### POST `/v1/uploads`

Inițiază upload. Idempotent.

Limite [CONFIRMAT]:

- `source=in_app`: `durationMs` ≤ 480000 (8 minute)
- `source=import`: `durationMs` ≤ 3600000 (1 oră), `byteSize` ≤ 8589934592 (8 GB)
- `byteSize` ≥ 16 MB sau `source=import` ⇒ `protocol=multipart` reluabil

```json
{
  "filename": "clip.mp4",
  "mimeType": "video/mp4",
  "byteSize": 18432000,
  "durationMs": 15000,
  "width": 1080,
  "height": 1920,
  "source": "in_app"
}
```

Response multipart:

```json
{
  "data": {
    "uploadId": "...",
    "videoId": "...",
    "protocol": "multipart",
    "partSizeBytes": 8388608,
    "s3UploadId": "...",
    "expiresAt": "2026-12-27T00:00:00Z"
  }
}
```

### POST `/v1/uploads/{uploadId}/parts`

Cere URL-uri pre-signed pentru un interval de părți.

```json
{ "partNumbers": [1, 2, 3] }
```

### GET `/v1/uploads/{uploadId}/parts`

Listează părțile deja acceptate (etag + size), pentru resume după kill app sau rețea pierdută.

### POST `/v1/uploads/{uploadId}/parts/{partNumber}/complete`

Clientul raportează ETag după PUT-ul părții. Idempotent.

### POST `/v1/uploads/{uploadId}/complete`

Închide multipart-ul sau PUT-ul. Pornește în fundal MediaConvert (HLS + DASH) + Rekognition. Răspuns imediat `processing`.

### POST `/v1/uploads/{uploadId}/abort`

Anulează sesiunea și AbortMultipartUpload.

### GET `/v1/uploads/{uploadId}`

Status upload + procesare fundal.

```json
{
  "data": {
    "uploadId": "...",
    "status": "processing",
    "bytesReceived": 18432000,
    "bytesExpected": 18432000,
    "processingProgressPct": 42,
    "moderationState": "not_scanned"
  }
}
```

### POST `/v1/videos/{videoId}/publish`

```json
{
  "caption": "Primul clip #chamey",
  "hashtags": ["chamey"],
  "coverAssetId": "...",
  "visibility": "public",
  "allowComments": true,
  "allowDuet": true,
  "allowDownload": false,
  "soundId": null,
  "scheduledAt": null
}
```

Publicarea reușește doar dacă procesarea e gata și moderarea automată nu a blocat. Altfel status `pending_moderation` / `processing`.

### PATCH `/v1/videos/{videoId}`

Caption, vizibilitate, comentarii.

### DELETE `/v1/videos/{videoId}`

Soft delete.

### GET `/v1/videos/{videoId}`

### GET `/v1/me/videos?status=&cursor=`

### GET `/v1/me/drafts`

### PUT `/v1/me/drafts/{clientId}`

### DELETE `/v1/me/drafts/{clientId}`

### POST `/v1/covers/upload`

Pre-signed pentru copertă/avatar (același pattern media).

### GET `/v1/me/scheduled-posts`

### POST `/v1/videos/{videoId}/schedule`

```json
{ "publishAt": "2026-12-26T18:00:00Z", "timezone": "Europe/Bucharest" }
```

### DELETE `/v1/scheduled-posts/{id}`

---

## 5. Interacțiuni

### POST `/v1/videos/{videoId}/like`

### DELETE `/v1/videos/{videoId}/like`

### POST `/v1/videos/{videoId}/bookmark`

### DELETE `/v1/videos/{videoId}/bookmark`

### POST `/v1/videos/{videoId}/share`

```json
{ "channel": "copy" }
```

### GET `/v1/videos/{videoId}/comments?sort=top&cursor=`

### POST `/v1/videos/{videoId}/comments`

```json
{ "body": "Super!", "parentId": null }
```

### DELETE `/v1/comments/{commentId}`

### POST `/v1/comments/{commentId}/like`

### DELETE `/v1/comments/{commentId}/like`

### POST `/v1/comments/{commentId}/pin`

Doar creatorul clipului.

### POST `/v1/users/{userId}/follow`

Dacă profil privat: `status: requested`.

### DELETE `/v1/users/{userId}/follow`

### POST `/v1/me/follow-requests/{userId}/accept`

### POST `/v1/me/follow-requests/{userId}/reject`

### DELETE `/v1/me/followers/{userId}`

Remove follower.

### POST `/v1/users/{userId}/block`

### DELETE `/v1/users/{userId}/block`

### GET `/v1/me/blocks?cursor=`

### POST `/v1/users/{userId}/mute`

### POST `/v1/reports`

```json
{
  "targetType": "video",
  "targetId": "...",
  "reasonCode": "spam",
  "details": "link repetat"
}
```

---

## 6. Mesaje

### GET `/v1/dm/threads?folder=primary|requests&cursor=`

### POST `/v1/dm/threads`

```json
{ "userId": "..." }
```

Creează sau întoarce thread-ul. 403 dacă politica DM interzice.

### GET `/v1/dm/threads/{threadId}/messages?cursor=`

### POST `/v1/dm/threads/{threadId}/messages`

Idempotent.

```json
{ "kind": "text", "body": "Salut!" }
```

### POST `/v1/dm/threads/{threadId}/read`

```json
{ "lastReadMessageId": "..." }
```

### POST `/v1/dm/threads/{threadId}/accept`

### POST `/v1/dm/threads/{threadId}/decline`

### DELETE `/v1/dm/threads/{threadId}`

Șterge pentru utilizatorul curent.

### POST `/v1/dm/threads/{threadId}/mute`

WebSocket (vezi §12) livrează `dm.message`, `dm.typing`, `dm.read`.

---

## 7. Notificări

### GET `/v1/notifications?category=&cursor=`

### POST `/v1/notifications/read`

```json
{ "ids": ["..."], "all": false }
```

### GET `/v1/notifications/unread-count`

### POST `/v1/devices/push-token`

```json
{ "deviceId": "...", "fcmToken": "...", "enabled": true }
```

### DELETE `/v1/devices/push-token`

---

## 8. LIVE

### GET `/v1/live/eligibility`

```json
{
  "data": {
    "eligible": false,
    "checks": [
      { "code": "age_adult", "ok": true },
      { "code": "phone_verified", "ok": true },
      { "code": "account_age_days", "ok": false, "required": 30, "actual": 12 },
      { "code": "min_followers", "ok": false, "required": 1000, "actual": 12 }
    ]
  }
}
```

Praguri **[CONFIRMAT]:** 18+, telefon verificat, cont ≥ 30 zile, ≥ 1.000 urmăritori.

### POST `/v1/live/sessions`

```json
{
  "title": "Desenez live",
  "category": "art",
  "giftsEnabled": true,
  "whoCanChat": "everyone",
  "moderatorIds": []
}
```

Response: `liveId`, `ingestEndpoint`, `streamKey` (o singură dată), `playbackUrl`.

### POST `/v1/live/sessions/{liveId}/end`

### GET `/v1/live/sessions/{liveId}`

### GET `/v1/live/now?cursor=`

LIVE-uri active.

### POST `/v1/live/sessions/{liveId}/join`

Viewer token / playback.

### POST `/v1/live/sessions/{liveId}/leave`

### POST `/v1/live/sessions/{liveId}/like`

Like-uri agregate, rate limited.

### POST `/v1/live/sessions/{liveId}/chat`

```json
{ "body": "Hai!" }
```

### DELETE `/v1/live/sessions/{liveId}/chat/{messageId}`

Host sau moderator.

### POST `/v1/live/sessions/{liveId}/moderators`

### DELETE `/v1/live/sessions/{liveId}/moderators/{userId}`

### POST `/v1/live/sessions/{liveId}/mute-user`

```json
{ "userId": "...", "durationSec": 600 }
```

### GET `/v1/gifts/catalog`

### POST `/v1/live/sessions/{liveId}/gifts`

Idempotent.

```json
{ "giftId": "...", "quantity": 1, "clientEventId": "..." }
```

422 dacă sold insuficient. Success: sold nou + `giftEventId`.

### GET `/v1/live/sessions/{liveId}/summary`

---

## 9. Chamey Studio

### GET `/v1/studio/overview`

### GET `/v1/studio/analytics?from=&to=`

### GET `/v1/studio/videos?status=&cursor=`

### GET `/v1/studio/videos/{videoId}/analytics?from=&to=`

### GET `/v1/studio/live?cursor=`

### GET `/v1/studio/comments?cursor=&unreplied=`

### GET `/v1/studio/monetization`

Eligibilitate, sold diamonds, KYC, prag retragere.

---

## 10. Portofel

### GET `/v1/wallet`

403/`BUSINESS_RULE` dacă vârsta < 18.

```json
{
  "data": {
    "coins": 240,
    "diamonds": 80,
    "diamondsHold": 0,
    "points": 1250,
    "walletAvailability": "available",
    "payoutAvailability": "available"
  }
}
```

### GET `/v1/wallet/eligibility`

Vârstă, țară, KYC, tax, AML, sancțiuni, payout availability.

### GET `/v1/wallet/packages`

Pachete coins + `productId` Google Play: 70; 350+15; 700+50; 1.400+150; 3.500+500; 7.000+1.200. Coins cumpărați nu expiră.

### POST `/v1/wallet/iap/google/confirm`

Idempotent. Clientul trimite purchase token după Billing.

```json
{ "productId": "coins_100", "purchaseToken": "...", "orderId": "..." }
```

Serverul verifică la Google Play Developer API, apoi creditează ledger.

### GET `/v1/wallet/ledger?currency=COIN|DIAMOND&cursor=`

### POST `/v1/wallet/kyc/start`

Pornește applicant Sumsub. Token SDK către client.

### GET `/v1/wallet/kyc`

### POST `/v1/wallet/pin`

```json
{ "pin": "482915", "pinConfirm": "482915" }
```

### POST `/v1/wallet/pin/reset`

```json
{ "password": "...", "mfaCode": "123456", "emailCode": "654321", "newPin": "482915" }
```

### POST `/v1/wallet/mfa/setup`

Obligatoriu înainte de prima retragere dacă MFA e off.

### GET `/v1/wallet/tax-profile`

### POST `/v1/wallet/tax-profile`

```json
{
  "taxResidence": "RO",
  "personType": "individual",
  "tin": "tokenized-or-vendor-collected",
  "formType": "local_w8_equivalent"
}
```

TIN-ul nu se loghează și nu se întoarce în clar.

### POST `/v1/wallet/payout-methods`

### GET `/v1/wallet/payout-methods`

### POST `/v1/wallet/withdrawals`

Idempotent. Verifică 18+, KYC Sumsub `approved`, tax profile `verified`, screening Sumsub `clear`, AML fără hold, `payout_availability=available`, PIN, MFA.

```json
{ "diamonds": 10000, "payoutMethodId": "...", "pin": "482915", "mfaCode": "123456" }
```

5 PIN-uri greșite → 429/`pin_locked` 15 min; 10 → 24 h.

### GET `/v1/wallet/withdrawals?cursor=`

### GET `/v1/wallet/payout-countries`

Lista țărilor cu `payout_availability`, pentru UI și Studio.

---

## 11. Puncte

### GET `/v1/points`

### GET `/v1/points/rules`

### GET `/v1/points/ledger?cursor=`

### POST `/v1/points/check-in`

Idempotent pe zi calendaristică în timezone user.

### GET `/v1/points/rewards`

### POST `/v1/points/rewards/{rewardId}/redeem`

Idempotent.

---

## 12. WebSocket realtime

Conectare: `wss://realtime.<domeniu-confirmat>?token=<access_token>`.
API Gateway WebSocket + Lambda `$connect`, `$disconnect`, `$default`.  
Connection id mapat în Redis: `userId → connections[]`.

Mesaje client → server:

```json
{ "action": "subscribe", "channel": "live:{liveId}" }
{ "action": "unsubscribe", "channel": "live:{liveId}" }
{ "action": "dm.typing", "threadId": "...", "isTyping": true }
{ "action": "live.chat", "liveId": "...", "body": "Hai!" }
{ "action": "ping" }
```

Mesaje server → client:

```json
{ "type": "live.chat", "liveId": "...", "message": { "id": "...", "author": {}, "body": "Hai!" } }
{ "type": "live.gift", "liveId": "...", "gift": { "code": "rose", "sender": "ana.pop", "quantity": 1 } }
{ "type": "live.stats", "liveId": "...", "viewers": 128, "likes": 900 }
{ "type": "live.ended", "liveId": "..." }
{ "type": "dm.message", "threadId": "...", "message": {} }
{ "type": "dm.typing", "threadId": "...", "userId": "...", "isTyping": true }
{ "type": "dm.read", "threadId": "...", "userId": "...", "lastReadMessageId": "..." }
{ "type": "notification.badge", "unread": 4 }
{ "type": "pong" }
```

Reguli:

- Chat LIVE poate merge și pe REST (`POST .../chat`) ca fallback; WS este calea principală.
- Serverul re-verifică mute, slow mode, filtre, block la fiecare mesaj.
- Conexiunile expiră cu token-ul; clientul reconectează cu backoff.
- Nu se trimit solduri complete pe WS; după gift, clientul face refresh wallet sau primește `wallet.updated` cu sold.

---

## 13. Moderare (utilizator)

### GET `/v1/me/sanctions`

### GET `/v1/me/moderation-notices?cursor=`

### POST `/v1/sanctions/{sanctionId}/appeal`

```json
{ "body": "Clipul este un tutorial de gătit, nu conținut violent." }
```

### GET `/v1/appeals/{appealId}`

API-ul consolei de moderatori este intern (`/internal/moderation/...`), autentificat separat, în afara clientului public.

---

## 14. GDPR

### GET `/v1/legal/{docType}?locale=ro&country=RO`

Alege pachetul pe locale + țară/regim. Fallback: același `docType`, locale `en`, `country` null.

### POST `/v1/privacy/consents`

Alias păstrat: `POST /v1/gdpr/consents`.

```json
{
  "policyVersion": "2026-12-01",
  "source": "settings",
  "choices": {
    "functional": true,
    "analytics": false,
    "personalization": true,
    "marketing": false
  }
}
```

Scrie `consent_events`. `necessary` este ignorat/forțat true.

### GET `/v1/privacy/consents`

Alias: `GET /v1/gdpr/consents`. Starea curentă + versiune politică + regim.

### GET `/v1/privacy/consents/history?cursor=`

Alias: `GET /v1/gdpr/consents/history`.

### POST `/v1/privacy/export`

Alias: `POST /v1/gdpr/export`.

### GET `/v1/privacy/export/{requestId}`

Alias: `GET /v1/gdpr/export/{requestId}`.

Când `ready`, `downloadUrl` pre-signed.

### POST `/v1/privacy/delete`

Alias: `POST /v1/gdpr/delete`.

```json
{ "password": "...", "confirmation": "ȘTERGE" }
```

### POST `/v1/privacy/delete/cancel`

Alias: `POST /v1/gdpr/delete/cancel`. În perioada de grație.

### GET `/v1/privacy/requests?cursor=`

Alias: `GET /v1/gdpr/requests`.

---

## 15. Transfer de urmăritori

### POST `/v1/follower-transfers`

409 dacă există transfer în ultimele 6 luni pe contul sursă.

```json
{ "targetUsername": "ana.studio", "reason": "Mut proiectul pe contul de creator" }
```

Creează `draft`. 409 dacă există transfer activ.

### POST `/v1/follower-transfers/{id}/verify-source`

```json
{ "password": "...", "emailCode": "123456" }
```

### POST `/v1/follower-transfers/{id}/verify-target`

Dovada destinației. Una din metode:

```json
{ "method": "email_otp", "emailCode": "654321" }
```

sau

```json
{ "method": "target_session_confirm", "targetAccessToken": "..." }
```

Token-ul destinației trebuie să aparțină `target_user_id` și să fie emis recent.

### GET `/v1/follower-transfers/{id}`

Status + contoare. Vizibil sursei și destinației.

### POST `/v1/follower-transfers/{id}/start`

Pornește fan-out doar dacă ambele verificări sunt complete. Idempotent.

### POST `/v1/follower-transfers/{id}/cancel`

Permis cât transferul e în așteptare (`verifying|verified|notifying|active` cu item-uri pending). Invitațiile pending devin `cancelled`.

### GET `/v1/follower-transfers?cursor=`

Istoric.

### GET `/v1/follower-transfers/{id}/items?status=&cursor=`

Doar owner-ii transferului.

### GET `/v1/me/follower-transfer-invites?cursor=`

Invitațiile primite de urmăritor.

### POST `/v1/follower-transfer-invites/{itemId}/accept`

Idempotent. Confirmare explicită. Mută follow-ul într-o tranzacție.

Response:

```json
{
  "data": {
    "itemId": "...",
    "status": "accepted",
    "nowFollowing": { "username": "ana.studio" },
    "unfollowed": { "username": "ana.pop" }
  }
}
```

### POST `/v1/follower-transfer-invites/{itemId}/decline`

Follow-ul rămâne la sursă.

Nicio rută nu mută follow-uri în masă fără accept per item.

---

## 16. Sistem

### GET `/v1/health`

Public, fără date interne.

### GET `/v1/config`

Remote config: min app version, feature flags, limite upload (8 min in-app, 1 h / 8 GB import, 16 MB prag multipart), gift confirmation threshold, locale-uri enabled, applicationId așteptat `app.chamey.android`.

### POST `/v1/support/tickets`

---

## 17. Mapare ecrane → endpoint-uri (esențial)

| Ecran | Endpoint-uri principale |
| --- | --- |
| SCR-SIGNUP | `POST /auth/signup` |
| SCR-FEED-HOME | `GET /feed/for-you`, `GET /feed/following`, `POST /feed/events` |
| SCR-PUBLISH | `POST /uploads`, parts multipart, `POST /uploads/{id}/complete`, `GET /uploads/{id}`, `POST /videos/{id}/publish` |
| SCR-COUNTRY-GATE | `GET /compliance/policy` |
| SCR-WALLET-WITHDRAW | `GET /wallet/eligibility`, `POST /wallet/withdrawals` |
| SCR-PROFILE-OTHER | `GET /users/{username}`, `POST /users/{id}/follow` |
| SCR-DM-THREAD | `GET/POST /dm/threads/{id}/messages` + WS |
| SCR-LIVE-HOST | `POST /live/sessions`, WS live, `POST .../end` |
| SCR-WALLET-BUY | `GET /wallet/packages`, `POST /wallet/iap/google/confirm` |
| SCR-FT-START | `POST /follower-transfers` + verify + start |
| SCR-NOTIF-FOLLOWER-TRANSFER | `POST /follower-transfer-invites/{id}/accept|decline` |
| SCR-EXPORT-DATA | `POST /gdpr/export` |

---

## 18. Securitate API

- TLS 1.2+ peste tot.
- WAF: rate limit, SQLi/XSS managed rules, geo opțional.
- JWT scurt (60 min) + refresh rotativ.
- Pre-signed S3: TTL 15 min, Content-Type și Content-Length condiționate, prefix `uploads/{userId}/`.
- CloudFront signed cookies/URLs pentru media privată / followers-only.
- Lambda în VPC pentru Aurora; RDS Proxy.
- Secrete în Secrets Manager.
- Loguri fără parole, tokeni, purchase tokeni în clar.
- CORS: doar originile aplicației; Android nativ nu depinde de CORS, dar API-ul nu e public-browser by default.

---

## 19. Exemple de erori frecvente

Sold insuficient:

```json
{
  "error": {
    "code": "BUSINESS_RULE",
    "message": "Nu ai suficiente monede.",
    "details": [{ "issue": "insufficient_coins", "required": 50, "balance": 12 }],
    "requestId": "..."
  }
}
```

Transfer neverificat:

```json
{
  "error": {
    "code": "CONFLICT",
    "message": "Verifică ambele conturi înainte să trimiți invitațiile.",
    "details": [{ "issue": "target_not_verified" }],
    "requestId": "..."
  }
}
```

---

## 20. Criterii de acceptanță API

- Fiecare modul din Etapa 0 are endpoint-urile de mai sus sau un subset marcat în roadmap pentru etapa respectivă.
- Toate scrierile de ledger și acceptările de transfer sunt idempotente.
- Paginarea este cursor-based pe listele lungi.
- Erorile respectă envelope-ul unic.
- WebSocket autentifică la connect și reautorizează subscribe pe canal LIVE/DM.
- Upload-ul respectă 8 minute / 1 oră / 8 GB și resume multipart.
- Portofelul și payout-ul aplică 18+, KYC, taxe, AML, sancțiuni și matricea de țară.
- `Accept-Language` livrează EN/RO și cade pe EN.
- Sunetele: favorite, trim, mixer, opt-out, report, copyright check.
- Retragerea cere PIN + MFA; LIVE aplică 18+, telefon, 30 zile, 1.000 urmăritori.
- Transferul expiră în 14 zile și e limitat la 1 / 6 luni.
- Endpoint-urile de paritate de mai jos sunt pe etape; v1 expune doar ce e în Etapele 1–13.

## 21. API pe etape pentru modulele de paritate

### v1

- `GET /v1/videos/{id}/captions?locale=`
- `PATCH /v1/videos/{id}/captions` — editare creator
- `POST /v1/videos/{id}/download` — URL cu semn Chamey dacă download e permis
- `GET /v1/discover/trending`

### Etapa 14

- `POST /v1/videos/{id}/mirror`
- `POST /v1/videos/{id}/quote` `{ startMs, endMs }`
- `POST /v1/comments/{id}/video-reply`

### Etapa 15

- `POST /v1/day-posts` / `GET /v1/day-posts/tray` / `DELETE /v1/day-posts/{id}`
- `POST /v1/frames` / `GET /v1/frames/{id}`

### Etapa 16

- `GET /v1/lenses`
- `POST /v1/videos/{id}/captions/translate`

### Etapa 17

- `POST /v1/videos/{id}/repost` / `DELETE /v1/videos/{id}/repost`
- `CRUD /v1/series`
- `GET /v1/feed/known` / `GET /v1/feed/local`

### Etapa 18

- `GET/PATCH /v1/me/wellbeing`
- `POST /v1/family/links`

### Etapa 19

- `POST /v1/live/{id}/stage/invite`
- `POST /v1/live/{id}/duel`
- `POST /v1/creators/{id}/circle/subscribe`

### Etapa 20

- `GET /v1/shelf/products` / `POST /v1/shelf/orders` / `GET /v1/shelf/orders/{id}`

### Etapa 21

- `POST /v1/signal/boosts` / `POST /v1/signal/campaigns`
- `GET /v1/signal/ads/{id}/why`

### Etapa 22

- aceleași rute Studio/feed pentru Chamey Web, cu CORS și domeniu confirmat.
