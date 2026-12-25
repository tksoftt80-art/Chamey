# 08 — Decizii confirmate și întrebări deschise

Acest fișier separă ce a confirmat proprietarul de ce mai lipsește. Implementarea urmează deciziile confirmate. Etapa 1 **nu** începe până când proprietarul scrie explicit **„Aprobat”**.

Data confirmărilor din acest update: **25 decembrie 2026**.

---

## 1. Decizii confirmate

| ID | Decizie | Status |
| --- | --- | --- |
| Q-PROD-01 | Filmare în app: max **8 minute**. Import din telefon: max **1 oră**. | **Confirmat** |
| Q-PROD-02 | Prima lansare include **LIVE** și **portofel complet** (coins, cadouri, diamonds, payout). | **Confirmat** |
| Q-PROD-03 | Lansare **globală**. Limbi start: **EN + RO**, i18n extensibil (UI, notificări, texte legale pe țări). | **Confirmat** |
| Q-PROD-08a | ApplicationId: **`app.chamey.android`**. | **Confirmat** |
| Q-TECH-01 | Regiune principală AWS: **`eu-central-1` (Frankfurt)** + **CloudFront global**. | **Confirmat** |
| Q-TECH-03 | Import 1 oră: **multipart reluabil S3**, limită **8 GB**, procesare fundal MediaConvert + Rekognition, streaming adaptiv **HLS/DASH**. | **Confirmat** |
| Q-TECH-04 | Structură repo: **monorepo**. | **Confirmat** |
| Q-TECH-05 | IaC: **AWS CDK**. | **Confirmat** |
| Q-TECH-09a | Cont AWS: **contul firmei**, cu **alerte de buget**. Costul nu limitează funcționalitățile v1. | **Confirmat** |
| Q-LEG-01 | Vârstă: **16+** aplicație, **18+** portofel / monetizare / retragere, ajustate dinamic după matricea de țară. | **Confirmat** |
| Q-LEG-06 | Date primare în `eu-central-1`; CDN global. | **Confirmat** |
| Q-LEG-10 | Compliance global: GDPR UE/SEE, UK GDPR, CCPA/CPRA, LGPD etc.; taxe; KYC; AML; sancțiuni OFAC/UE/ONU; payout pe țară. | **Confirmat** |

Detalii operaționale: `09-country-compliance.md`.

Limita de 8 GB pentru importul de 1 oră este limita clară de mărime cerută; acoperă un fișier 1080p de o oră cu marjă. Dacă proprietarul vrea altă cifră, se actualizează docs înainte de Etapa 3.

---

## 2. Întrebări rămase deschise

### Produs

#### Q-PROD-04 — Follow pe hashtag
**Nuanță.** Recomandare: nu în v1.

#### Q-PROD-05 — Duet / remix
**Nuanță.** Recomandare: flag există, feature UI nu în v1.

#### Q-PROD-06 — Drafturi în cloud
**Nuanță.** Recomandare: local în v1.

#### Q-PROD-07 — Temă implicită
**Nuanță.** Recomandare: dark implicit.

#### Q-PROD-08b — Domeniu final
**Deschis.** ApplicationId e confirmat. Domeniul (`chamey.app` sau altul) rămâne de confirmat înainte de certificate, deep link-uri HTTPS și Play listing. Până atunci API-ul e documentat ca `api.<domeniu-confirmat>`.

#### Q-PROD-09 — Cont business / brand
**Nuanță.** Recomandare: doar personal în v1.

#### Q-PROD-10 — Descărcare clipuri
**Nuanță.** Recomandare: off default, watermark on.

### Monetizare și portofel

#### Q-MON-01 — Curs coins și pachete
**BLOCANT etapa portofel.** Prețuri pe țară/monedă Play, câte coins costă cadoul de bază.

#### Q-MON-02 — Rata diamonds / cadou
**BLOCANT etapa portofel.** Recomandare: `diamond_yield` unic în catalog.

#### Q-MON-03 — Prag și metodă de retragere / vendor payout
**BLOCANT etapa portofel.** Recomandare: provider cu KYC; prag ~50 EUR; hold 14 zile. Vendorul exact e deschis.

#### Q-MON-04 — PIN portofel
**Nuanță.** Recomandare: opțional.

#### Q-MON-05 — Expirare coins
**BLOCANT etapa portofel.** Recomandare: coins cumpărați nu expiră; promo pot expira.

#### Q-MON-06 — Refund și chargeback
**BLOCANT etapa portofel.** Recomandare: debit dacă soldul permite; altfel `wallet_risk`.

#### Q-MON-07 — Cine poate primi diamonds
**Parțial confirmat:** payout doar 18+ și KYC. Rămâne de confirmat dacă acumularea pe LIVE cere urmăritori minimi.

#### Q-MON-08 — TVA și facturare
**BLOCANT lansare plătită.** Play colectează de regulă taxa pe coins. Contabilul confirmă OSS/UK VAT și documentele Chamey.

#### Q-MON-09 — Praguri AML exacte
**BLOCANT etapa portofel.** Docs propun payout min 50 EUR, hold 14 zile, max 2.000 EUR/zi — de confirmat.

### LIVE

#### Q-LIVE-01 — Eligibilitate LIVE
**BLOCANT etapa LIVE.** 18+ e confirmat. Rămân: zile vechime, follow-eri minimi, telefon.

#### Q-LIVE-02 — Durată maximă LIVE și replay
**Nuanță.** Recomandare: 4 h, replay 30 zile.

#### Q-LIVE-03 — Guest / co-host
**Nuanță.** Recomandare: nu în prima versiune LIVE.

#### Q-LIVE-04 — IVS Chat vs WebSocket
**Nuanță.** Recomandare: WebSocket propriu.

#### Q-LIVE-05 — LIVE și adolescenți
**Parțial confirmat:** host 18+. Vizionarea de către 16–17 rămâne permisă pe conținut `general`, dacă nu decideți altfel.

#### Q-LIVE-06 — Cadouri pe VOD
**Nuanță.** Recomandare: doar LIVE în v1.

### Transfer urmăritori

Rămân deschise Q-FT-01 … Q-FT-08 (cine inițiază, expirare 14 zile recomandat, undo 24 h, unfollow sursă după accept, limite anti-abuz, dovada destinației, minori, transfer cross-border). Recomandările din versiunea anterioară rămân valabile până la confirmare.

### Legal

#### Q-LEG-02 — Entitate juridică, DPO, sediu
**BLOCANT lansare publică.**

#### Q-LEG-03 — Grație ștergere cont
**Nuanță.** Recomandare: 14 zile.

#### Q-LEG-04 — Retenție după ștergere
**BLOCANT etapa confidențialitate.** Recomandările anterioare rămân.

#### Q-LEG-05 — Temeiuri legale
**BLOCANT etapa confidențialitate.** De validat juridic pe fiecare regim.

#### Q-LEG-07 — DSA / obligații platformă UE
**BLOCANT lansare UE.**

#### Q-LEG-08 — Muzică licențiată
**BLOCANT upload.** Recomandare: doar audio original în v1.

#### Q-LEG-09 — Cine redactează textele legale
**BLOCANT lansare.** Inclusiv pachete pe țară/regim, EN + RO.

#### Q-LEG-11 — Vendor screening sancțiuni
**BLOCANT payout.** OFAC/UE/ONU sunt confirmate ca liste; vendorul nu.

#### Q-LEG-12 — Lista finală de țări cu payout `available` la lansare
**BLOCANT payout.** Matricea există; seed-ul `available` trebuie confirmat.

### Tehnic

#### Q-TECH-02 — MFA
**BLOCANT etapa conturi.** Recomandare: email verificat obligatoriu; TOTP opțional.

#### Q-TECH-06 — Subtitrări automate
**Nuanță.** Recomandare: fără Transcribe în v1.

#### Q-TECH-07 — OpenSearch vs trgm
**Nuanță.** Recomandare: trgm la început.

#### Q-TECH-08 — Ranking For You
**Nuanță.** Recomandare: euristic v1.

#### Q-TECH-09b — Pragurile exacte ale alertelor de buget
**Deschis.** Contul firmei și existența alertelor sunt confirmate. Lipsesc sumele USD pentru `dev` / `staging` / `prod` și destinatarii notificărilor.

#### Q-TECH-10 — Vendor KYC
**BLOCANT payout.** Recomandare: același vendor ca payout-ul, dacă e posibil.

#### Q-TECH-11 — Moderare umană și SLA
**BLOCANT moderare.** Recomandare: coadă internă, 24 h în beta.

#### Q-TECH-12 — RPO/RTO
**Nuanță.** Recomandare: RPO 5 min, RTO 4 h.

#### Q-TECH-13 — Limbă CDK
**Nuanță.** CDK e confirmat. Recomandare: TypeScript.

---

## 3. Ce mai trebuie înainte de „Aprobat” / Etapa 1

Nu mai blochează planificarea: scope v1, limbi, applicationId, regiune, monorepo, CDK, vârste, limite video, cont AWS.

Mai sunt utile, dar Etapa 1 poate porni după „Aprobat” cu valori temporare documentate:

1. **Q-PROD-08b** — domeniul final
2. **Q-TECH-09b** — pragurile USD ale alertelor de buget
3. **Q-TECH-13** — TypeScript vs altă limbă CDK (recomandat TypeScript)

Înainte de portofel/payout rămân obligatorii vendorii KYC/payout/sancțiuni, lista de țări `available`, pragurile AML și confirmarea fiscală.

---

## 4. Jurnal de decizii

| ID | Decizie | Data | Cine |
| --- | --- | --- | --- |
| Q-PROD-01 | Filmare 8 min; import 1 oră | 2026-12-25 | proprietar |
| Q-PROD-02 | LIVE + portofel complet în prima lansare | 2026-12-25 | proprietar |
| Q-PROD-03 | Lansare globală; EN + RO; i18n extensibil | 2026-12-25 | proprietar |
| Q-PROD-08a | applicationId `app.chamey.android` | 2026-12-25 | proprietar |
| Q-TECH-01 | `eu-central-1` + CloudFront global | 2026-12-25 | proprietar |
| Q-TECH-03 | Multipart reluabil, 8 GB, HLS/DASH, procesare fundal | 2026-12-25 | proprietar |
| Q-TECH-04 | Monorepo | 2026-12-25 | proprietar |
| Q-TECH-05 | AWS CDK | 2026-12-25 | proprietar |
| Q-TECH-09a | Cont AWS firmă + alerte buget; costul nu taie scope-ul | 2026-12-25 | proprietar |
| Q-LEG-01 | 16+ app, 18+ portofel, matrice pe țară | 2026-12-25 | proprietar |
| Q-LEG-10 | Compliance global: privacy, taxe, KYC, AML, sancțiuni, payout | 2026-12-25 | proprietar |
