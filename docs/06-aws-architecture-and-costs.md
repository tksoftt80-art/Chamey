# 06 — Arhitectura AWS și estimare de costuri

Arhitectura țintă pentru Chamey pe AWS, fluxurile principale, securitate, scalare și o estimare lunară pe trei praguri: **MVP**, **10.000 MAU**, **100.000 MAU**.

Prețurile sunt listă publică, orientative, regiune de referință **eu-central-1 (Frankfurt)** unde există diferență față de us-east-1, altfel us-east-1. Nu includ TVA, support plan AWS, Google Play fee, KYC vendor sau salarii de moderare. Cursul și prețurile AWS se reconfirmă înainte de Etapa 1.

---

## 1. Principii de arhitectură

- Serverless first: API Gateway + Lambda + Aurora Serverless v2 până când un serviciu justifică alt model.
- Media grea nu trece prin Lambda: clientul uploadează direct în S3 cu URL pre-signed; redarea vine din CloudFront.
- Sursa de adevăr relațională: Aurora PostgreSQL.
- Redis: cache, rate limit, presence, typing, contoare fierbinți.
- Evenimente: transactional outbox → EventBridge → SQS workers.
- LIVE: Amazon IVS, nu un stack RTMP construit de la zero.
- Date personale UE: regiune Frankfurt; CloudFront global pentru playback.

---

## 2. Diagramă de arhitectură

```mermaid
flowchart TB
  subgraph client [Android Chamey]
    App[Kotlin + Compose]
  end

  subgraph edge [Edge]
    CF[CloudFront]
    WAF[AWS WAF]
    APIGW_REST[API Gateway REST]
    APIGW_WS[API Gateway WebSocket]
  end

  subgraph identity [Identitate]
    Cognito[Cognito User Pool]
    SES[Amazon SES]
  end

  subgraph compute [Compute]
    LAuth[Lambda Auth/Profile]
    LFeed[Lambda Feed]
    LMedia[Lambda Media]
    LSocial[Lambda Social/DM]
    LLive[Lambda LIVE]
    LWallet[Lambda Wallet]
    LGdpr[Lambda GDPR/Transfer]
    LWs[Lambda WS handlers]
    Workers[Lambda Workers SQS]
  end

  subgraph data [Date]
    Aurora[(Aurora PostgreSQL)]
    Proxy[RDS Proxy]
    Redis[(ElastiCache Redis)]
    OS[OpenSearch]
  end

  subgraph media [Media]
    S3In[S3 ingest]
    S3Out[S3 renditions]
    MC[MediaConvert]
    Rek[Rekognition]
    IVS[Amazon IVS]
  end

  subgraph async [Evenimente]
    EB[EventBridge]
    SQS[SQS + DLQ]
    SNS[SNS]
    FCM[FCM]
  end

  App --> WAF --> APIGW_REST
  App --> APIGW_WS
  App --> Cognito
  App --> CF
  App --> S3In
  App --> IVS
  APIGW_REST --> LAuth & LFeed & LMedia & LSocial & LLive & LWallet & LGdpr
  APIGW_WS --> LWs
  LAuth --> Cognito
  LAuth --> SES
  LAuth & LFeed & LMedia & LSocial & LLive & LWallet & LGdpr --> Proxy --> Aurora
  LFeed & LSocial & LLive & LWs --> Redis
  LFeed --> OS
  LMedia --> S3In
  S3In --> MC --> S3Out --> CF
  S3In --> Rek
  LLive --> IVS
  IVS --> S3Out
  LAuth & LMedia & LWallet & LGdpr --> EB --> SQS --> Workers
  Workers --> SNS --> FCM
  Workers --> SES
  Workers --> Aurora
```

---

## 3. Servicii AWS și rol

| Serviciu | Rol în Chamey |
| --- | --- |
| Cognito | înregistrare, login, refresh, MFA, politici parolă |
| API Gateway REST | API public `/v1` |
| API Gateway WebSocket | DM realtime, chat LIVE, presence |
| Lambda | business logic, workers, authorizers |
| Aurora PostgreSQL Serverless v2 | utilizatori, social, clipuri metadata, ledger, GDPR, transfer |
| RDS Proxy | pooling conexiuni Lambda → Aurora |
| ElastiCache Redis | cache feed/profil, rate limit, typing, view counters, WS connections |
| S3 | originale, renditions, coperți, export GDPR, replay LIVE |
| MediaConvert | HLS ABR + thumbnail/preview + watermark download |
| CloudFront | playback, imagini, signed URLs pentru conținut restricționat |
| Rekognition | moderare video/imagine (nuditate, violență, etc.) |
| IVS | ingest LIVE, transcodare live, playback low-latency, recording |
| EventBridge | bus de domeniu (`video.uploaded`, `gift.sent`, `transfer.started`) |
| SQS + DLQ | procesare asincronă, retry, izolare |
| SNS | fan-out push către FCM; alarme |
| SES | verificare email, reset parolă, export gata, securitate |
| OpenSearch | căutare useri, clipuri, hashtag, sunete |
| Secrets Manager | chei IVS, Google Play, furnizor KYC |
| KMS | chei pentru Aurora, S3, exporturi |
| WAF | protecție API și CloudFront |
| CloudWatch + X-Ray | loguri, metrici, tracing, alarme |
| Step Functions | fluxuri lungi: procesare video, export GDPR, fan-out transfer (alternativă: SQS + workers; Step Functions recomandat pentru transfer și GDPR) |
| IAM | roluri least privilege per Lambda |
| Backup | backup Aurora, versioning S3 |

Servicii complementare necesare, chiar dacă nu erau în lista scurtă din brief: **IVS, ElastiCache, EventBridge, SQS, SNS, SES, OpenSearch, RDS Proxy, WAF, KMS, Secrets Manager, Step Functions, FCM**.

---

## 4. Fluxuri principale

### 4.1 Upload, transcodare, moderare, CDN

```mermaid
sequenceDiagram
  participant App
  participant API
  participant S3
  participant MC as MediaConvert
  participant Rek as Rekognition
  participant DB as Aurora
  participant CF as CloudFront

  App->>API: POST /v1/uploads
  API->>DB: upload_jobs + video uploading
  API-->>App: pre-signed PUT
  App->>S3: upload original
  App->>API: POST /uploads/{id}/complete
  API->>MC: start HLS job
  API->>Rek: start video moderation
  MC->>S3: renditions + cover candidates
  Rek-->>API: labels
  API->>DB: moderation_jobs + status
  alt clean
    API->>DB: published sau pending publish
  else flagged
    API->>DB: pending_moderation / coadă umană
  else blocked
    API->>DB: rejected
  end
  App->>CF: GET master.m3u8
```

Pași:

1. Validare tip, mărime, durată, sancțiuni, email verificat.
2. Pre-signed URL, prefix `uploads/{userId}/{videoId}/original`.
3. Complete: verifică HEAD S3 (size, checksum dacă e trimis).
4. MediaConvert: HLS 360/540/720/1080 după sursă, 30 fps cap, AAC audio.
5. Rekognition Video: `StartContentModeration`; praguri conservative; orice label peste prag → coadă umană, nu publicare automată.
6. Coperta trece prin Rekognition Image.
7. CloudFront servește doar renditions, nu originalele. Origin Access Control pe S3.
8. Notificare creator: procesat / respins / în review.

### 4.2 Feed și redare

1. Client cere `/feed/for-you`.
2. Lambda citește candidate din Redis (precompute) + Aurora (Following).
3. Ranking aplică semnale, negative signals, restricted mode, blocks.
4. Răspunsul conține URL-uri CloudFront HLS, nu S3.
5. Player-ul face prefetch după setarea de stocare.
6. Evenimentele de watch se trimit batch; worker-ul scrie `watch_events` și actualizează agregate.

MVP: ranking euristic (recency + engagement + interese + following boost). Model ML propriu: etapă ulterioară.

### 4.3 LIVE

```mermaid
sequenceDiagram
  participant Host
  participant API
  participant IVS
  participant WS as WebSocket
  participant Viewer
  participant Wallet

  Host->>API: POST /live/sessions
  API->>IVS: create/get channel
  API-->>Host: ingest + stream key
  Host->>IVS: RTMPS ingest
  Viewer->>API: POST /live/{id}/join
  Viewer->>IVS: playback
  Viewer->>WS: subscribe live:{id}
  Viewer->>WS: live.chat
  WS-->>Viewer: chat fan-out
  Viewer->>API: POST gifts
  API->>Wallet: ledger coin debit + diamond credit
  API->>WS: live.gift
  Host->>API: end
  IVS->>IVS: recording to S3
```

Chat-ul nu trece prin IVS Chat obligatoriu; Chamey folosește WebSocket propriu pentru control pe mute, filtre, cadouri și audit. IVS Chat rămâne opțiune dacă volumul o cere (**[DESCHIS]** Q-LIVE-04).

### 4.4 Notificări

1. Eveniment de domeniu în outbox (`comment.created`, `follow.created`, `transfer.invite`).
2. Worker construiește `notifications` in-app.
3. Dacă preferința push e on și quiet hours permit, SNS → FCM.
4. Like-urile se agregă.
5. Notificările de securitate, sancțiune și plată ignoră quiet hours pentru in-app; push-ul de securitate rămâne activ.

### 4.5 Transfer urmăritori

```mermaid
sequenceDiagram
  participant Source
  participant Target
  participant API
  participant SF as Step Functions
  participant Follower

  Source->>API: create transfer
  Source->>API: verify-source
  Target->>API: verify-target
  Source->>API: start
  API->>SF: fan-out
  SF->>Follower: notificare individuală
  Follower->>API: accept sau decline
  alt accept
    API->>API: mută follow în tranzacție + audit
  else decline/expire
    API->>API: follow rămâne la sursă
  end
```

Fan-out: batch-uri de 100 urmăritori, SQS, retry, DLQ. Fiecare item are status propriu. Job de expirare zilnic.

### 4.6 Portofel

1. Client cumpără prin Google Play Billing.
2. `POST /wallet/iap/google/confirm` verifică token-ul la Google.
3. Tranzacție SQL: `iap_purchases` + `ledger_entries` credit COIN + update balance.
4. Cadou: debit COIN sender + credit DIAMOND host, atomic.
5. Retragere: hold DIAMOND, review, payout extern, apoi `withdraw_paid` sau release.

### 4.7 GDPR export / ștergere

Step Functions:

- Export: colectează profil, clipuri metadata, comentarii, DM (ale userului), ledger, consimțăminte, transferuri → ZIP în S3 → email + in-app.
- Delete: grație → anonimizare → ștergere media după retenție → păstrare ledger pseudonimizat dacă există obligație legală.

---

## 5. Securitate

- Cont AWS separat prod / non-prod.
- IAM Identity Center pentru oameni; Lambda roles fără `*` pe S3/KMS.
- S3 Block Public Access; CloudFront OAC.
- Originalele video nu sunt publice.
- Signed cookies pentru clipuri `followers` / `private`.
- Cognito: parole compromise check, lockout, email verification obligatorie pentru write social.
- WAF pe API și CloudFront.
- Criptare în tranzit TLS; at rest KMS.
- Audit: `auth_events`, `ledger_entries`, `consent_events`, `follower_transfer_audit`, `moderation_actions`.
- Backup și restore testat.
- GuardDuty + Security Hub recomandate din MVP (cost mic).
- Minori: politici DM/LIVE aplicate server-side.
- Rekognition nu este singurul filtru; există coadă umană și raportări.

---

## 6. Scalare

| Componentă | MVP | 10k MAU | 100k MAU |
| --- | --- | --- | --- |
| Lambda | concurrency modest, reserved pe auth/feed | reserved + provisioned pe feed/login | provisioned concurrency pe hot paths |
| Aurora | Serverless 0.5–4 ACU | 2–8 ACU + 1 reader | 8–32 ACU + 2 readers + RDS Proxy |
| Redis | cache.t4g.micro/small | cache.t4g.medium | cluster multi-AZ |
| OpenSearch | t3.small search | 2 noduri | 3+ noduri sau Serverless |
| SQS | standard queues | concurrency workers | separate queues per domeniu |
| CloudFront | 1 distribuție media + 1 API opțional | idem | cache policies fine, origin shield |
| IVS | on demand | on demand | monitorizare canale concurente |

Feed-ul For You la 100k MAU nu se calculează full-scan în request: job-uri precompute liste candidate per cohortă + re-rank ușor per user.

---

## 7. Ipoteze de trafic pentru costuri

Ipoteze comune, de ajustat după beta:

| Ipoteză | MVP | 10.000 MAU | 100.000 MAU |
| --- | --- | --- | --- |
| MAU | 1.000 | 10.000 | 100.000 |
| DAU / MAU | 25% | 30% | 30% |
| DAU | 250 | 3.000 | 30.000 |
| Minute vizionate / DAU / zi | 25 | 30 | 35 |
| Bitrate mediu playback | 1.2 Mbps | 1.5 Mbps | 1.6 Mbps |
| Clipuri noi / zi | 40 | 400 | 4.000 |
| Durată medie clip | 18 s | 20 s | 22 s |
| LIVE ore host / zi | 2 | 20 | 150 |
| Spectatori medii / LIVE | 8 | 15 | 25 |
| Mesaje DM / DAU / zi | 2 | 4 | 5 |
| Regiune date | eu-central-1 | eu-central-1 | eu-central-1 |
| Playback | CloudFront EU | CloudFront EU | CloudFront EU + NA mic |

### 7.1 Trafic video VOD estimat

Formula: `DAU × minute/zi × 30 × bitrate_Mbps × 60 / 8 / 1024` ≈ GB/lună.

- MVP: 250 × 25 × 30 × 1.2 × 60 / 8 / 1024 ≈ **1.650 GB/lună**
- 10k: 3000 × 30 × 30 × 1.5 × 60 / 8 / 1024 ≈ **29.700 GB/lună**
- 100k: 30000 × 35 × 30 × 1.6 × 60 / 8 / 1024 ≈ **369.000 GB/lună**

CloudFront pay-as-you-go EU: ~0.085 USD/GB primele 10 TB, apoi trepte mai mici. La 100k MAU, CDN-ul domină factura. Un plan CloudFront flat-rate sau commit poate schimba cifra; estimarea de mai jos folosește pay-as-you-go conservator pe trepte.

### 7.2 Transcodare

Minute output ≈ minute sursă × număr renditions. Presupunem 3 renditions medii.

- MVP: 40 × 0.3 min × 30 × 3 ≈ 1.080 min output. Mix Basic HD ~0.015 USD/min → **~20–40 USD**
- 10k: 400 × 0.33 × 30 × 3 ≈ 12.000 min → **~200–350 USD**
- 100k: 4000 × 0.37 × 30 × 3 ≈ 133.000 min → **~2.000–3.500 USD**

### 7.3 LIVE (IVS)

Prețuri orientative: input Standard ~2 USD/oră; output HD ~0.072 USD/viewer-oră.

- MVP: 2 h/zi × 30 × 2 = 120 USD input; 2 × 8 × 30 × 0.072 ≈ 35 USD output → **~155 USD**
- 10k: 20 × 30 × 2 = 1.200; 20 × 15 × 30 × 0.072 ≈ 648 → **~1.850 USD**
- 100k: 150 × 30 × 2 = 9.000; 150 × 25 × 30 × 0.072 ≈ 8.100 → **~17.100 USD**

Dacă se folosește IVS Basic pentru host-uri mici, input-ul scade, dar ABR-ul live dispare. Recomandare: Standard pentru calitate.

### 7.4 Rekognition

Video moderation se taxează pe minut analizat. Ordin de mărime: ~0.10 USD/minut (de reconfirmat pe pagina oficială la implementare).

- MVP: 40 × 0.3 × 30 ≈ 360 min → **~36 USD**
- 10k: ~4.000 min → **~400 USD**
- 100k: ~44.000 min → **~4.400 USD**

Optimizare ulterioară: eșantionare cadre + Rekognition Image pentru clipuri scurte, dacă politica de moderare o permite. Până atunci, estimarea rămâne pe Video.

---

## 8. Estimare costuri lunare AWS

Cifrele sunt **ordine de mărime**, rotunjite. Scopul este bugetarea, nu factura exactă.

### 8.1 MVP (~1.000 MAU)

| Linie | USD / lună | Note |
| --- | --- | --- |
| Cognito | 0–25 | free tier MAU probabil suficient |
| API Gateway REST + WS | 15–40 | trafic mic |
| Lambda | 10–30 | |
| Aurora Serverless v2 + storage + Proxy | 80–160 | 0.5–2 ACU mediu, eu-central-1 mai scump decât us-east-1 |
| ElastiCache | 15–30 | nod mic |
| S3 storage + requests | 10–25 | |
| CloudFront VOD | 80–160 | ~1.6 TB, după 1 TB free |
| MediaConvert | 20–40 | |
| Rekognition | 30–50 | |
| IVS | 120–200 | chiar și LIVE puțin costă |
| OpenSearch | 30–70 | cel mai mic nod util |
| SQS/SNS/EventBridge/SES | 5–15 | |
| WAF + CloudWatch + KMS + Backup | 25–50 | |
| Step Functions | 1–5 | |
| **Total MVP** | **~450–900** | fără LIVE, podeaua scade cu ~150 |

### 8.2 10.000 MAU

| Linie | USD / lună | Note |
| --- | --- | --- |
| Cognito | 0–50 | 10k MAU aproape de free/low tier, de verificat SKU |
| API Gateway | 80–150 | |
| Lambda | 80–180 | |
| Aurora + Proxy + reader | 250–450 | |
| ElastiCache | 50–90 | |
| S3 | 40–80 | acumulare renditions |
| CloudFront VOD | 2.200–2.700 | ~30 TB |
| MediaConvert | 200–350 | |
| Rekognition | 350–500 | |
| IVS | 1.600–2.100 | |
| OpenSearch | 120–220 | |
| Cozi / email / push | 20–40 | |
| WAF / logs / KMS / Backup / GuardDuty | 80–150 | |
| **Total 10k MAU** | **~5.200–7.100** | CDN + LIVE ≈ 70%+ |

### 8.3 100.000 MAU

| Linie | USD / lună | Note |
| --- | --- | --- |
| Cognito | 400–1.200 | depinde de SKU Essentials vs Lite |
| API Gateway | 600–1.200 | |
| Lambda | 700–1.500 | |
| Aurora + readers + Proxy | 1.200–2.500 | |
| ElastiCache | 200–400 | |
| S3 | 300–700 | |
| CloudFront VOD | 18.000–26.000 | ~360 TB, trepte volum |
| MediaConvert | 2.000–3.500 | |
| Rekognition | 3.500–5.000 | |
| IVS | 15.000–19.000 | |
| OpenSearch | 400–800 | |
| Cozi / email / push | 80–150 | |
| WAF / logs / KMS / Backup / GuardDuty | 300–600 | |
| **Total 100k MAU** | **~43.000–63.000** | sensibil la minute vizionate și ore LIVE |

### 8.4 Ce mișcă factura cel mai mult

1. Minute vizionate × bitrate (CloudFront)
2. Ore LIVE × spectatori (IVS)
3. Minute moderate / transcodate
4. Aurora doar după ce compute-ul media e sub control

Leviere:

- data saver default pe mobile
- cap 720p pe rețea celulară
- HLS eficient, nu MP4 progresiv
- cache CloudFront lung pe renditions imuabile
- Rekognition pe proxy low-res pentru moderare
- eligibilitate LIVE ca să nu existe canale goale
- IVS recording doar dacă replay e on

---

## 9. Costuri din afara AWS (neincluse în total)

- Google Play: comision IAP (de regulă 15% în programele pentru dezvoltatori mici, de confirmat)
- FCM: de regulă fără cost Google pentru volumul uzual
- Furnizor KYC / payout
- Domeniu, certificate (ACM e gratuit)
- Moderatori umani
- Texte legale / DPO
- Apple — nu e în scope (doar Android)

---

## 10. Medii

| Mediu | Scop | Diferențe |
| --- | --- | --- |
| `dev` | dezvoltare | un singur AZ unde e posibil, fără WAF strict, date fictive |
| `staging` | QA / demo | aceleași servicii ca prod, capacitate mică |
| `prod` | utilizatori | Multi-AZ Aurora, backup, WAF, alarme, GuardDuty |

Etapa 0 nu creează aceste medii.

---

## 11. Observabilitate minimă

- Alarmă 5xx API, latency p95 feed, DLQ depth, Aurora ACU/CPU, Redis evictions, MediaConvert failures, Rekognition failures, IVS ingest errors, ledger imbalance (sumă credite/debite), GDPR job overdue.
- Dashboard: MAU/DAU, upload success, time-to-publish, gift success, transfer accept rate.
- Log retention: 30 zile app, 18 luni auth/audit după politică.

---

## 12. Criterii de acceptanță arhitectură

- Niciun original video public.
- Upload-ul nu trece prin Lambda body.
- Ledger-ul nu se actualizează fără rând de tranzacție.
- Transferul are fan-out asincron și accept per urmăritor.
- Există DLQ pe fiecare coadă critică.
- Estimarea de costuri este revizuită cu calculatorul AWS înainte de lansarea plătită.
