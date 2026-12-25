# 08 — Întrebări deschise

Decizii care lipsesc înainte de Etapa 1 sau înainte de etapele pe care le blochează. Fiecare întrebare are opțiuni și o **recomandare**. Proprietarul poate alege altfel; implementarea urmează răspunsul, nu recomandarea, după ce e consemnat.

Legendă:

- **BLOCANT Etapa 1** — fără răspuns, fundația pornește pe presupuneri riscante
- **BLOCANT etapă ulterioară** — poate aștepta, dar nu etapa indicată
- **Nuanță** — se poate lansa cu recomandarea implicită

---

## 1. Produs

### Q-PROD-01 — Durata maximă a unui clip
**BLOCANT Etapa 3.**  
Opțiuni: 15 s / 60 s / 180 s / 10 min.  
**Recomandare:** 15 s și 60 s la lansare; 180 s după ce moderarea și costurile de transcodare sunt stabile.  
Impact: cameră, validări upload, MediaConvert, Rekognition.

### Q-PROD-02 — Scope-ul primei lansări publice
**BLOCANT Etapa 1 (planificare).**  
Opțiuni: (A) social video fără LIVE/portofel; (B) tot stack-ul din brief; (C) A + transfer urmăritori.  
**Recomandare:** A pentru primul build public închis (beta), apoi LIVE + portofel, apoi transfer dacă există creatori de migrat.  
Impact: roadmap, costuri, store listing.

### Q-PROD-03 — Piețe și limbi la lansare
**BLOCANT Etapa 1.**  
Opțiuni: doar România / RO+EN / UE.  
**Recomandare:** UI română + engleză, lansare România, conținut în orice limbă.  
Impact: SES templates, moderare text, legal, CloudFront.

### Q-PROD-04 — Follow pe hashtag
**Nuanță.**  
Opțiuni: da / nu în v1.  
**Recomandare:** nu în v1; hashtag-ul rămâne pagină de descoperire.

### Q-PROD-05 — Duet / remix
**BLOCANT Etapa 3 (flag) / Etapa 4 (feature).**  
Opțiuni: nu în v1 / da.  
**Recomandare:** flag `allowDuet` există, feature-ul UI nu se construiește în v1.

### Q-PROD-06 — Drafturi în cloud
**Nuanță.**  
Opțiuni: doar local / sync cloud.  
**Recomandare:** local în v1; sync după ce upload-ul e stabil.

### Q-PROD-07 — Temă implicită
**Nuanță.**  
Opțiuni: dark / light / system.  
**Recomandare:** dark implicit, cu light și system în setări. Feed-ul rămâne imersiv închis.

### Q-PROD-08 — Nume pachet Android și domenii
**BLOCANT Etapa 1.**  
Opțiuni: `app.chamey.android`, `com.chamey.app`, altul; domenii `chamey.app` / altul.  
**Recomandare:** confirmați disponibilitatea `chamey.app` și a applicationId înainte de Play Console.

### Q-PROD-09 — Cont business / brand
**Nuanță.**  
Opțiuni: doar personal / și business.  
**Recomandare:** doar personal în v1.

### Q-PROD-10 — Descărcare clipuri
**Nuanță.**  
Opțiuni: off default / on default.  
**Recomandare:** off default, creatorul poate activa; watermark on.

---

## 2. Monetizare și portofel

### Q-MON-01 — Curs coins și pachete
**BLOCANT Etapa 10.**  
Opțiuni: pachete 100 / 500 / 1200 / 2500 coins, prețuri RON de stabilit.  
**Recomandare:** 5 pachete, bonus mic pe pachetele mari, prețuri aliniate cu Play Console.  
Trebuie decis și câte coins costă cadoul de bază.

### Q-MON-02 — Câte diamonds produce un cadou
**BLOCANT Etapa 10.**  
Opțiuni: 50% / 60% / altă rată din valoarea coins.  
**Recomandare:** rată unică publicată în catalog (`diamond_yield`), fără negociere per creator în v1.

### Q-MON-03 — Prag și metodă de retragere
**BLOCANT Etapa 10.**  
Opțiuni: IBAN SEPA / provider payout (Stripe Connect, Payoneer etc.).  
**Recomandare:** provider cu KYC inclus; prag minim echivalent ~50 EUR; hold 14 zile anti-fraudă.

### Q-MON-04 — PIN portofel
**Nuanță.**  
Opțiuni: obligatoriu / opțional / deloc.  
**Recomandare:** opțional, plus confirmare la cadouri peste prag.

### Q-MON-05 — Expirare coins
**BLOCANT Etapa 10 (legal + ledger).**  
Opțiuni: nu expiră / expiră după N luni.  
**Recomandare:** coins cumpărați nu expiră; coins promo pot expira, marcați distinct în ledger.

### Q-MON-06 — Refund și chargeback
**BLOCANT Etapa 10.**  
**Recomandare:** la refund Google, debit coins dacă soldul permite; dacă au fost cheltuiți, sold negativ interzis — cont marcat `wallet_risk` și review uman.

### Q-MON-07 — Cine poate primi diamante
**BLOCANT Etapa 10.**  
Opțiuni: orice host LIVE / doar KYC / prag urmăritori.  
**Recomandare:** acumulare permisă după eligibilitate LIVE; retragerea doar după KYC 18+.

### Q-MON-08 — TVA și facturare coins
**BLOCANT Etapa 10.**  
Google Play gestionează de regulă vânzarea către consumator. Confirmați cu contabilul ce documente emite Chamey.

---

## 3. LIVE

### Q-LIVE-01 — Reguli de eligibilitate
**BLOCANT Etapa 9.**  
Opțiuni exemplu: 18+; cont ≥ 7 zile; ≥ 50 urmăritori; fără sancțiuni; email verificat.  
**Recomandare:** 18+, 7 zile, 50 urmăritori, fără sancțiuni active. Telefon verificat doar dacă abuzul o cere.

### Q-LIVE-02 — Durată maximă și replay
**Nuanță.**  
**Recomandare:** max 4 ore / sesiune; replay on default, retenție 30 zile, apoi ștergere sau arhivare.

### Q-LIVE-03 — Guest / co-host pe LIVE
**Nuanță.**  
**Recomandare:** nu în prima versiune LIVE; doar host + moderatori chat.

### Q-LIVE-04 — IVS Chat vs WebSocket propriu
**BLOCANT Etapa 9.**  
**Recomandare:** WebSocket propriu pentru control și audit; reevaluare la 100k MAU.

### Q-LIVE-05 — LIVE pentru minori
**BLOCANT Etapa 9.**  
**Recomandare:** minorii nu pot găzdui; pot viziona LIVE-uri `general` dacă restricted mode permite.

### Q-LIVE-06 — Cadouri în afara LIVE
**Nuanță.**  
Opțiuni: doar LIVE / și pe clipuri VOD.  
**Recomandare:** doar LIVE în v1.

---

## 4. Transfer de urmăritori

### Q-FT-01 — Cine poate iniția
**BLOCANT Etapa 8.**  
Opțiuni: orice user / doar Studio / doar după review manual.  
**Recomandare:** cont ≥ 30 zile, email verificat, fără sancțiuni; primul transfer al unui cont cu >10.000 urmăritori trece prin review uman.

### Q-FT-02 — Termen de expirare invitație
**BLOCANT Etapa 8.**  
Opțiuni: 7 / 14 / 30 zile.  
**Recomandare:** 14 zile; reminder in-app la 7 zile și la 13 zile.

### Q-FT-03 — Undo după accept
**BLOCANT Etapa 8.**  
Opțiuni: fără undo / undo 24 h / undo până la expirarea transferului.  
**Recomandare:** undo 24 h, o singură dată, readuce follow-ul la sursă dacă sursa încă există.

### Q-FT-04 — Ce se întâmplă cu follow-ul la sursă după accept
**BLOCANT Etapa 8.**  
Opțiuni: unfollow sursă automat / rămâne following la ambele.  
**Recomandare:** după accept, following la destinație și unfollow la sursă, ca să nu dubleze. Textul invitației spune asta clar.

### Q-FT-05 — Limite anti-abuz
**BLOCANT Etapa 8.**  
**Recomandare:** 1 transfer activ / sursă; max 3 transferuri / 30 zile / owner; destinația nu poate primi mai mult de 2 transferuri / 30 zile; cooldown 7 zile după anulare.

### Q-FT-06 — Dovada proprietății destinației
**BLOCANT Etapa 8.**  
Opțiuni: OTP email destinație / login destinație pe același device / ambele.  
**Recomandare:** re-auth sursă + OTP email destinație + confirmare dintr-o sesiune a destinației. Trei factori, nu doar username.

### Q-FT-07 — Urmăritori minori sau conturi private
**BLOCANT Etapa 8.**  
**Recomandare:** minorii primesc invitația cu același accept explicit; nu se aplică reguli diferite de mutare. Conturile șterse/blocate sunt `skipped`.

### Q-FT-08 — Transfer între țări / conturi cu email diferit
**Nuanță.**  
**Recomandare:** permis dacă ambele dovezi reușesc; emailurile diferite sunt normale (cont personal vs creator).

---

## 5. Legal și GDPR

### Q-LEG-01 — Vârsta minimă
**BLOCANT Etapa 1.**  
Opțiuni: 13 / 14 / 16 / 18.  
**Recomandare:** 16 ani pentru România/UE până la opinia juridică; sub 16 blocat. Dacă se alege 13–15, e obligatoriu un flux parental.

### Q-LEG-02 — Entitate juridică, DPO, sediu
**BLOCANT înainte de lansare publică.**  
Trebuie: denumire firmă, CUI, adresă, contact privacy, dacă există DPO.

### Q-LEG-03 — Perioadă de grație la ștergere
**BLOCANT Etapa 7.**  
Opțiuni: 7 / 14 / 30 zile.  
**Recomandare:** 14 zile, contul e dezactivat imediat, ștergerea se poate anula în grație.

### Q-LEG-04 — Retenție după ștergere
**BLOCANT Etapa 7.**  
**Recomandare:** PII șters/anonimizat după grație; ledger păstrat 5–10 ani dacă legea financiar-contabilă o cere, cu user pseudonimizat; loguri auth 18 luni; chat LIVE 30 zile.

### Q-LEG-05 — Temeiuri legale pe activități
**BLOCANT Etapa 7.**  
Propunere de validat juridic:

| Activitate | Temei propus |
| --- | --- |
| Cont, feed de bază, securitate | contract |
| Moderare, fraudă, sancțiuni | interes legitim + obligație legală |
| Analytics produs | consimțământ |
| Personalizare For You avansată | consimțământ |
| Marketing | consimțământ |
| KYC / retrageri | obligație legală + contract |
| Transfer urmăritori | contract + consimțământul urmăritorului pentru mutare |

### Q-LEG-06 — Locație date și transferuri extra-UE
**BLOCANT Etapa 1.**  
**Recomandare:** date primare în eu-central-1; FCM/Google Play implică procesatori SUA — trebuie acoperiți în Privacy Policy (SCC).

### Q-LEG-07 — Conținut generat de utilizatori și DSA
**BLOCANT înainte de lansare UE.**  
Chamey va avea obligații de notice-and-action, statement of reasons, punct de contact. Confirmați dacă vă încadrați ca platformă online și calendarul de conformitate.

### Q-LEG-08 — Muzică și drepturi de autor
**BLOCANT Etapa 3 (bibliotecă sunete).**  
Opțiuni: doar sunet original / bibliotecă licențiată / ambele.  
**Recomandare:** v1 doar audio original + upload propriu; bibliotecă licențiată ulterior. Fără rip din alte platforme.

### Q-LEG-09 — Textele legale
**BLOCANT lansare.**  
Cine redactează Termeni, Privacy, Community Guidelines, KYC notice, transfer notice?

---

## 6. Tehnic și AWS

### Q-TECH-01 — Regiune AWS
**BLOCANT Etapa 1.**  
Opțiuni: eu-central-1 / eu-west-1 / altă regiune.  
**Recomandare:** eu-central-1 pentru latență RO/UE și rezidență.

### Q-TECH-02 — MFA și verificare la login
**BLOCANT Etapa 2.**  
Opțiuni: MFA off / email OTP / TOTP.  
**Recomandare:** email verificat obligatoriu; MFA TOTP opțional în setări; challenge email la dispozitiv nou.

### Q-TECH-03 — Limită upload
**BLOCANT Etapa 3.**  
Opțiuni: 100 MB / 250 MB / 500 MB; multipart peste 20 MB.  
**Recomandare:** 250 MB, multipart peste 16 MB, max 1080p la ingest v1.

### Q-TECH-04 — Un repo sau două
**BLOCANT Etapa 1.**  
Opțiuni: monorepo / `chamey-android` + `chamey-backend`.  
**Recomandare:** monorepo în acest repository, foldere `android/` și `backend/` la Etapa 1.

### Q-TECH-05 — IaC
**BLOCANT Etapa 1.**  
Opțiuni: CDK / Terraform / SAM.  
**Recomandare:** AWS CDK (TypeScript) pentru API + media; de confirmat preferința echipei.

### Q-TECH-06 — Subtitrări automate
**Nuanță.**  
Opțiuni: Amazon Transcribe / fără v1.  
**Recomandare:** fără v1; captions manuale opționale.

### Q-TECH-07 — Căutare
**Nuanță Etapa 4.**  
Opțiuni: OpenSearch / doar PostgreSQL trgm.  
**Recomandare:** trgm în MVP; OpenSearch de la 10k MAU sau când căutarea pe caption devine lentă.

### Q-TECH-08 — Ranking For You
**Nuanță Etapa 4.**  
**Recomandare:** euristic v1 (interese, engagement rate, recency, following boost, negative signals). Fără ML antrenat până există date.

### Q-TECH-09 — Conturi AWS și billing alarm
**BLOCANT Etapa 1.**  
Cine deține organizația AWS? Alarmă de buget la ce prag pentru `dev` și `prod`?

### Q-TECH-10 — Furnizor KYC
**BLOCANT Etapa 10.**  
Opțiuni: Stripe Identity, Onfido, Sumsub, altul.  
**Recomandare:** același vendor ca payout-ul, ca să nu duplicăm documentele.

### Q-TECH-11 — Moderare umană
**BLOCANT Etapa 5.**  
Cine moderează în beta? SLA pentru cazurile flagged?  
**Recomandare:** coadă internă + 24 h SLA în beta.

### Q-TECH-12 — Backup și RPO/RTO
**Nuanță Etapa 13.**  
**Recomandare:** RPO 5 min (Aurora PITR), RTO 4 h în MVP.

---

## 7. Întrebări pe care proprietarul trebuie să le închidă înainte de Etapa 1

Acestea blochează fundația. Restul pot primi recomandarea implicită până la etapa lor.

1. **Q-PROD-02** — Ce intră în prima lansare?
2. **Q-PROD-03** — Piețe și limbi?
3. **Q-PROD-08** — ApplicationId și domeniu?
4. **Q-LEG-01** — Vârsta minimă?
5. **Q-LEG-06** — Confirmare regiune date UE?
6. **Q-TECH-01** — Regiune AWS?
7. **Q-TECH-04** — Monorepo sau repo-uri separate?
8. **Q-TECH-05** — Unealta IaC?
9. **Q-TECH-09** — Cont AWS, owner billing, alarmă buget?
10. **Q-PROD-01** — Durata maximă clip (poate veni imediat după kickoff, dar înainte de Etapa 3)?

Dacă nu există răspuns până la startul Etapei 1, se aplică recomandările de mai sus și se notează ca decizii provizorii în PR-ul de fundație.

---

## 8. Jurnal de decizii

După răspunsuri, completați:

| ID | Decizie | Data | Cine |
| --- | --- | --- | --- |
| | | | |
