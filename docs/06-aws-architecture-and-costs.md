# 06 — Arhitectura AWS și estimare de costuri

Arhitectura țintă pentru Chamey pe AWS, fluxurile principale, securitate, scalare și o estimare lunară pe trei praguri: **MVP**, **10.000 MAU**, **100.000 MAU**.

Decizii confirmate: regiune principală **eu-central-1 (Frankfurt)**, **CloudFront global**, lansare globală, LIVE + portofel în v1, clipuri importate până la 1 oră, IaC **AWS CDK TypeScript**, Stripe Connect + Sumsub, alerte buget **100 / 300 / 500 USD**. Costul nu reduce scope-ul v1.

Prețurile sunt listă publică, orientative. Nu includ TVA, support plan AWS, Google Play fee, KYC/AML/sanctions vendor sau salarii de moderare. Cursul și prețurile AWS se reconfirmă înainte de lansarea plătită.

---

## 1. Principii de arhitectură

- Serverless first: API Gateway + Lambda + Aurora Serverless v2 până când un serviciu justifică alt model.
- Media grea nu trece prin Lambda: clientul uploadează direct în S3 (PUT mic sau multipart reluabil); redarea vine din CloudFront.
- Sursa de adevăr relațională: Aurora PostgreSQL.
- Redis: cache, rate limit, presence, typing, contoare fierbinți.
- Evenimente: transactional outbox → EventBridge → SQS workers.
- LIVE: Amazon IVS, nu un stack RTMP construit de la zero.
- Date personale: regiune Frankfurt (`eu-central-1`); CloudFront global pentru playback HLS/DASH.
- Infrastructura se descrie în **AWS CDK TypeScript**, în monorepo.
- Payout: Stripe Connect. KYC + sancțiuni: Sumsub.
- Sunet: extragere audio + fingerprint copyright; fără muzică protejată fără licență.
- Compliance pe țări (KYC, AML, sancțiuni, payout) rulează server-side; vezi `09-country-compliance.md`.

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
| MediaConvert | HLS + DASH ABR + thumbnail/preview + watermark download + extracție audio |
| Audio worker | Lambda/Fargate: AAC preview, waveform JSON, fingerprint job |
| Amazon Transcribe | Subtitrări vii EN+RO din Etapa 5; traducere și LIVE captions în Etapa 16 |
| S3 lifecycle | Ziua: expirare obiecte la 24 h + Amintiri dacă sunt salvate |
| Fingerprint vendor | copyright screening (ACRCloud propus; vendorul exact rămâne de confirmat operațional) |
| Stripe Connect | connected accounts + payout |
| Sumsub | KYC, liveness, screening OFAC/UE/ONU/UK |
| CloudFront | playback global HLS/DASH, imagini, signed URLs pentru conținut restricționat |
| AWS Budgets | alerte de buget pe contul firmei |
| AWS CDK TypeScript | provisioning IaC, inclusiv AWS Budgets 100/300/500 (codul apare abia după „Aprobat”) |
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
  API->>DB: upload_sessions + video uploading
  API-->>App: multipart UploadId + part URLs
  App->>S3: upload parts (resume dacă e nevoie)
  App->>API: POST /uploads/{id}/complete
  API->>MC: start HLS + DASH job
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

1. Validare tip, mărime, durată, sancțiuni comunitate, email verificat. Limite: in-app ≤ 8 min; import ≤ 1 oră și ≤ 8 GB.
2. Sesiune upload: PUT pentru fișiere mici in-app; **multipart reluabil** pentru import și orice fișier ≥ 16 MB. Prefix `uploads/{userId}/{videoId}/original`. Părți de 8 MiB. Sesiune 48 h.
3. Resume: clientul cere `GET /parts` și reurcă doar părțile lipsă.
4. Complete: CompleteMultipartUpload + HEAD S3 (size, checksum dacă e trimis).
5. Procesare în fundal: MediaConvert HLS + DASH 360/540/720/1080 după sursă, 30 fps cap, AAC audio. Unde e posibil, CMAF/fMP4 ca să nu dublăm inutil storage-ul.
6. Worker audio: extrage pista originală din S3, scrie `sounds/{soundId}/full.m4a`, preview, `waveform.json`, metadate durată/titlu. CloudFront servește preview-ul.
7. Fingerprint / copyright screening pe audio. Match protejat fără licență → mute sau block, coadă copyright. Fără muzică protejată fără licență.
8. Rekognition Video: `StartContentModeration`; praguri conservative; orice label peste prag → coadă umană.
9. Coperta trece prin Rekognition Image.
10. CloudFront global servește renditions și preview audio, nu originalele video.
11. Notificare creator: procesat / respins / în review / copyright.
12. Transcribe pornește pe pista audio; cue-urile se salvează în `caption_tracks`. Creatorul le poate edita. Eșecul Transcribe nu blochează publicarea; clipul iese fără subtitrări, cu retry.

### 4.2 Feed și redare

1. Client cere `/feed/for-you`.
2. Lambda citește candidate din Redis (precompute) + Aurora (Following).
3. Ranking aplică semnale, negative signals, restricted mode, blocks.
4. Răspunsul conține URL-uri CloudFront HLS și DASH, nu S3.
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
3. Tranzacție SQL: `iap_purchases` + `ledger_entries` credit COIN + update balance. Coins cumpărați nu expiră.
4. Cadou: debit COIN sender + credit DIAMOND host (50% split), atomic.
5. Retragere: PIN + MFA + KYC Sumsub + screening + hold DIAMOND → Stripe Connect payout → `withdraw_paid` sau release.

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
- WAF pe API și CloudFront, inclusiv geo block pentru țările `app_access = blocked`.
- Screening sancțiuni înainte de payout; hold dacă vendorul e indisponibil.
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

Ipoteze actualizate pentru lansare globală, LIVE + portofel în v1, filmare ≤ 8 min și import ≤ 1 oră. De ajustat după beta.

| Ipoteză | MVP | 10.000 MAU | 100.000 MAU |
| --- | --- | --- | --- |
| MAU | 1.000 | 10.000 | 100.000 |
| DAU / MAU | 25% | 30% | 30% |
| DAU | 250 | 3.000 | 30.000 |
| Minute vizionate / DAU / zi | 28 | 34 | 40 |
| Bitrate mediu playback | 1.2 Mbps | 1.5 Mbps | 1.6 Mbps |
| Clipuri noi / zi | 40 | 400 | 4.000 |
| Mix durată | 90% in-app ~45 s; 10% import ~8 min | idem | idem |
| Durată medie sursă | ~1.5 min | ~1.5 min | ~1.6 min |
| LIVE ore host / zi | 2 | 20 | 150 |
| Spectatori medii / LIVE | 8 | 15 | 25 |
| Mesaje DM / DAU / zi | 2 | 4 | 5 |
| Regiune date | eu-central-1 | eu-central-1 | eu-central-1 |
| Playback | CloudFront global | CloudFront global | CloudFront global |
| Mix trafic CDN | 40% EU, 30% NA, 20% APAC, 10% alte | idem | idem |

### 7.1 Trafic video VOD estimat

Formula: `DAU × minute/zi × 30 × bitrate_Mbps × 60 / 8 / 1024` ≈ GB/lună.

- MVP: 250 × 28 × 30 × 1.2 × 60 / 8 / 1024 ≈ **1.850 GB/lună**
- 10k: 3000 × 34 × 30 × 1.5 × 60 / 8 / 1024 ≈ **33.600 GB/lună**
- 100k: 30000 × 40 × 30 × 1.6 × 60 / 8 / 1024 ≈ **422.000 GB/lună**

CloudFront pay-as-you-go: ~0.085 USD/GB EU/US pe primele trepte; APAC și America de Sud sunt mai scumpe. Pentru lansare globală folosim un blend ~0.095 USD/GB. La 100k MAU, CDN-ul domină factura.

### 7.2 Transcodare

Minute sursă × ~3.5 rendition-echivalent (HLS + DASH, cu CMAF unde se poate).

- MVP: 40 × 1.5 × 30 ≈ 1.800 min sursă → **~90–140 USD**
- 10k: 400 × 1.5 × 30 ≈ 18.000 min → **~900–1.400 USD**
- 100k: 4000 × 1.6 × 30 ≈ 192.000 min → **~9.000–14.000 USD**

Un singur import de 1 oră costă cât zeci de clipuri scurte; mixul de 10% importuri trage media în sus.

### 7.3 LIVE (IVS) — inclus în v1

Prețuri orientative: input Standard ~2 USD/oră; output HD ~0.072 USD/viewer-oră.

- MVP: 2 h/zi × 30 × 2 = 120 USD input; 2 × 8 × 30 × 0.072 ≈ 35 USD output → **~155 USD**
- 10k: 20 × 30 × 2 = 1.200; 20 × 15 × 30 × 0.072 ≈ 648 → **~1.850 USD**
- 100k: 150 × 30 × 2 = 9.000; 150 × 25 × 30 × 0.072 ≈ 8.100 → **~17.100 USD**

Recomandare: IVS Standard pentru ABR live.

### 7.4 Rekognition

~0.10 USD/minut analizat (de reconfirmat).

- MVP: ~1.800 min → **~180 USD**
- 10k: ~18.000 min → **~1.800 USD**
- 100k: ~192.000 min → **~19.200 USD**

Clipurile de 1 oră fac moderarea video una dintre liniile mari. Optimizare ulterioară: proxy low-res pentru analiză, fără a scoate moderarea din v1.

### 7.5 Portofel

Cost AWS incremental mic (Lambda, Aurora, ledger). Costurile KYC/AML/payout sunt în afara AWS.

---

## 8. Estimare costuri lunare AWS

Cifrele sunt **ordine de mărime**, rotunjite. Scope-ul v1 include LIVE, portofel, upload 1 h și trafic global. Costul nu taie aceste funcții.

### 8.1 MVP (~1.000 MAU)

| Linie | USD / lună | Note |
| --- | --- | --- |
| Cognito | 0–25 | free tier MAU probabil suficient |
| API Gateway REST + WS | 20–50 | WS pentru LIVE + DM |
| Lambda | 15–40 | include workers media și wallet |
| Aurora Serverless v2 + storage + Proxy | 80–160 | eu-central-1 |
| ElastiCache | 15–30 | |
| S3 storage + requests | 25–60 | originale mai lungi + HLS/DASH |
| CloudFront VOD global | 100–190 | ~1.8 TB, blend global |
| MediaConvert | 90–140 | HLS + DASH |
| Rekognition | 150–220 | durată medie mai mare |
| Audio extract + fingerprint | 20–60 | preview/waveform + copyright vendor, parțial în afara AWS |
| Transcribe subtitrări | 30–80 | ~0.024 USD/min batch, ordin de mărime; EN+RO |
| IVS | 120–200 | LIVE în v1 |
| OpenSearch | 30–70 | |
| SQS/SNS/EventBridge/SES | 5–15 | |
| WAF + CloudWatch + KMS + Backup + Budgets | 25–55 | |
| Step Functions | 1–5 | |
| **Total MVP** | **~800–1.450** | v1 + audio + subtitrări, trafic mic |

### 8.2 10.000 MAU

| Linie | USD / lună | Note |
| --- | --- | --- |
| Cognito | 0–50 | |
| API Gateway | 100–180 | |
| Lambda | 100–220 | |
| Aurora + Proxy + reader | 250–450 | |
| ElastiCache | 50–90 | |
| S3 | 80–160 | |
| CloudFront VOD global | 2.800–3.500 | ~34 TB blend |
| MediaConvert | 900–1.400 | |
| Rekognition | 1.500–2.100 | |
| Audio extract + fingerprint | 150–400 | |
| Transcribe subtitrări | 300–700 | |
| IVS | 1.600–2.100 | |
| OpenSearch | 120–220 | |
| Cozi / email / push | 20–40 | |
| WAF / logs / KMS / Backup / GuardDuty / Budgets | 80–160 | |
| **Total 10k MAU** | **~8.200–12.000** | CDN + LIVE + moderare + audio + Transcribe |

### 8.3 100.000 MAU

| Linie | USD / lună | Note |
| --- | --- | --- |
| Cognito | 400–1.200 | |
| API Gateway | 600–1.200 | |
| Lambda | 800–1.700 | |
| Aurora + readers + Proxy | 1.200–2.500 | |
| ElastiCache | 200–400 | |
| S3 | 600–1.200 | |
| CloudFront VOD global | 24.000–34.000 | ~422 TB blend global |
| MediaConvert | 9.000–14.000 | |
| Rekognition | 16.000–22.000 | |
| Audio extract + fingerprint | 1.500–4.000 | |
| Transcribe subtitrări | 3.000–7.000 | |
| Post-lansare Ziua/Cadre/Raft/Semnal | separat | nu e în totalul v1; storage + CDN + ads infra se estimează la etapa lor |
| IVS | 15.000–19.000 | |
| OpenSearch | 400–800 | |
| Cozi / email / push | 80–150 | |
| WAF / logs / KMS / Backup / GuardDuty / Budgets | 300–600 | |
| **Total 100k MAU** | **~75.000–112.000** | v1 inclusiv Transcribe; modulele post-lansare nu sunt incluse |

### 8.4 Ce mișcă factura cel mai mult

1. Minute vizionate × bitrate × mix geografic (CloudFront)
2. Ore LIVE × spectatori (IVS)
3. Minute moderate / transcodate, mai ales importurile lungi
4. Aurora doar după ce compute-ul media e sub control

Leviere care **nu** scot funcții din v1:

- data saver default pe mobile
- cap 720p pe rețea celulară
- CMAF pentru HLS+DASH
- cache CloudFront lung pe renditions imuabile
- Rekognition pe proxy low-res
- eligibilitate LIVE
- IVS recording doar dacă replay e on

### 8.5 Alerte de buget [CONFIRMAT]

Contul AWS al firmei are **AWS Budgets**, configurabile în CDK TypeScript.

Praguri implicite pe costul lunar total:

- **100 USD**
- **300 USD**
- **500 USD**

Notificare: emailul proprietarului. Pragurile rămân editabile fără schimbare de produs. Alarmele de anomalie pe CloudFront / MediaConvert / Rekognition / IVS / fingerprint rămân în CloudWatch.

---

## 9. Costuri din afara AWS (neincluse în total)

- Google Play: comision IAP (de regulă 15% în programele pentru dezvoltatori mici, de confirmat)
- FCM: de regulă fără cost Google pentru volumul uzual
- Stripe Connect (payout) și Sumsub (KYC + sancțiuni)
- Vendor fingerprint audio / copyright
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

- Alarmă 5xx API, latency p95 feed, DLQ depth, Aurora ACU/CPU, Redis evictions, MediaConvert failures, Rekognition failures, IVS ingest errors, ledger imbalance (sumă credite/debite), privacy job overdue, AML/sanctions hold backlog, AWS Budgets.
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
- Upload-ul de 1 oră este multipart reluabil; redarea este HLS/DASH prin CloudFront global.
- LIVE și portofelul sunt în arhitectura v1.
- Alertele de buget există pe contul AWS al firmei, la 100 / 300 / 500 USD.
- Pipeline-ul extrage sunetul și rulează copyright screening.
- Payout trece prin Stripe Connect; KYC/sancțiuni prin Sumsub.
