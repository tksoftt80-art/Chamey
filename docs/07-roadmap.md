# 07 — Planul pe etape

Plan de livrare după Etapa 0. Fiecare etapă are dependențe, livrabile și criterii de acceptanță. Ordinea protejează securitatea, ledger-ul și GDPR înainte de creștere și monetizare.

Etapa 0 (acest PR) livrează doar documentația. **Etapa 1 începe numai după ce proprietarul scrie explicit „Aprobat”.** Până atunci nu se scrie cod, CDK sau schelet de aplicație.

Prima lansare publică include LIVE, portofel complet (coins, cadouri, diamonds, payout Stripe Connect), upload import până la 1 oră, „Folosește sunetul”, lansare globală EN+RO și compliance pe țări. Costul nu reduce acest scope. Launch blockers (AML final, taxe, entitate, DPO, texte legale) nu blochează Etapa 1, dar blochează lansarea publică.

---

## Vedere de ansamblu

| Etapă | Nume | Rezultat |
| --- | --- | --- |
| 0 | Documentație | Specificații complete în `/docs` |
| 1 | Fundație | Monorepo, AWS CDK TypeScript, Budgets 100/300/500, schelet Android, Cognito, i18n EN/RO |
| 2 | Conturi și profil | Signup, login, sesiuni, profil, țară, vârstă 16+, setări de bază |
| 3 | Upload și redare | Multipart 1 h / filmare 8 min, extragere sunet, HLS+DASH, CloudFront, player |
| 4 | Feed și interacțiuni | For You/Following, like, comentarii, follow, share, bookmark |
| 5 | Moderare și siguranță | Rekognition, fingerprint copyright, SLA, block sunete |
| 6 | Mesaje și notificări | DM, cereri, push, inbox |
| 7 | Confidențialitate, țări și setări complete | GDPR/UK/CCPA/LGPD, matrice țară, export, ștergere |
| 8 | Transfer urmăritori | 14 zile, anulare pending, 1 / 6 luni |
| 9 | LIVE | 18+, telefon, 30 zile, 1.000 urmăritori — **în v1** |
| 10 | Portofel și cadouri | pachete coins, split 50/50, PIN+MFA, Sumsub, Stripe Connect — **în v1** |
| 11 | Puncte | acumulare, redeem, anti-abuz |
| 12 | Chamey Studio | analytics, programări, monetizare UI |
| 13 | Hardening și lansare | performanță, cost, abuse, store listing |
| 14 | Oglindă și Citat | reacție alăturată, citat 5 s |
| 15 | Ziua și Cadre | efemer 24 h, carusel foto |
| 16 | Lentile și accesibilitate extinsă | efecte, traducere captions, TTS |
| 17 | Redistribuie, Serii, PiP, feed-uri | social discovery |
| 18 | Timp și familie | well-being, family pairing |
| 19 | LIVE extins și Cerc | multi-guest, duel, abonamente |
| 20 | Raft | shop, checkout, TVA |
| 21 | Semnal | boost și ads |
| 22 | Chamey Web | player și Studio Web |

Etapele 8–12 pot fi reordonate parțial, cu condiția ca 1–7 să fie stabile. Prima lansare publică **nu** iese fără LIVE, portofel, payout, upload 1 h și compliance pe țări. Portofelul nu se lansează fără ledger, KYC/AML/sancțiuni și moderare LIVE.

---

## Etapa 0 — Documentație

**Dependențe:** niciuna.

**Livrabile:**

- `/docs/README.md` și fișierele `01`–`10`
- PR în `tksoftt80-art/Chamey`

**Acceptanță:**

- Toate modulele din brief sunt acoperite, plus compliance pe țări
- Nu există cod sursă adăugat
- Deciziile confirmate sunt integrate; întrebările rămase sunt listate
- Etapa 1 rămâne blocată până la mesajul explicit „Aprobat”

---

## Etapa 1 — Fundație

**Dependențe:** proprietarul scrie explicit **„Aprobat”**. Confirmate: monorepo, AWS CDK TypeScript, `eu-central-1`, applicationId `app.chamey.android`, cont AWS firmă, Budgets 100/300/500 USD. Domeniul rămâne de confirmat; Etapa 1 poate folosi un domeniu temporar documentat.

**Livrabile:**

- Monorepo: `android/`, `backend/`, `infra/` (CDK TypeScript) — create abia în Etapa 1
- Aplicație Android goală, applicationId `app.chamey.android`, temă Chamey, i18n EN/RO, ecrane placeholder
- Cont AWS al firmei: `dev`/`staging` în `eu-central-1`, Cognito, API Gateway health, Aurora goală, AWS Budgets 100/300/500 USD pe emailul proprietarului
- Pipeline CI: lint, unit teste, assemble debug
- Remote config minim (`GET /v1/config`)
- Observabilitate de bază

**Acceptanță:**

- Un build Android pornește pe emulator și arată splash + welcome în EN și RO
- `GET /v1/health` răspunde din staging
- Nicio cheie secretă în repo
- Tema folosește token-urile din design system
- Stack-ul CDK de staging se poate sintetiza

**În afara etapei:** feed real, upload, plăți.

---

## Etapa 2 — Conturi și profil

**Dependențe:** Etapa 1.

**Livrabile:**

- Signup, verificare email, login, refresh, logout
- Reset parolă, schimbare parolă
- Age gate și `age_band`
- Profil propriu/altul, editare profil, avatar upload
- Sesiuni și dispozitive
- Setări cont + securitate + limbă
- Country gate + age gate 16+ (sau pragul mai mare al țării)
- Guest mode limitat

**Acceptanță:**

- Un utilizator nou își verifică emailul și ajunge pe profil
- Username duplicat e respins
- Logout revocă sesiunea
- Reset parola invalidează sesiunile vechi
- Sub `min_app_age` al țării nu se creează cont
- 16–17 ani intră ca adolescent, fără portofel
- Ecranele au loading/error/offline

---

## Etapa 3 — Upload și redare

**Dependențe:** Etapa 2.

**Livrabile:**

- Cameră max 8 minute + import max 1 oră / 8 GB + editor + copertă + publish
- Multipart reluabil S3
- Procesare fundal MediaConvert HLS + DASH + Rekognition + extragere sunet
- Fingerprint copyright pe audio
- Subtitrări vii: Transcribe + editor creator
- Player: viteză, Cadru curat, descărcare cu semn
- CloudFront global, player ABR
- Status procesare pe profil + notificare
- Drafturi locale
- „Folosește sunetul”: pagină sunet, favorite, cameră preselectată, trim, mixer, atribuire autor

**Acceptanță:**

- Un clip filmat și un import lung ajung în profil, redabile HLS/DASH prin CloudFront
- Originalul nu e public
- Upload întrerupt se reia din părțile deja urcate
- Filmarea peste 8 minute și importul peste 1 oră sau 8 GB sunt respinse client + server
- Un sunet original poate fi refolosit din pagina sunetului; opt-out și match copyright blochează folosirea nouă
- Muzica protejată fără licență nu se publică
- Stări uploading / processing / error sunt vizibile; utilizatorul poate părăsi ecranul în timpul procesării

---

## Etapa 4 — Feed și interacțiuni

**Dependențe:** Etapa 3.

**Livrabile:**

- For You euristic + Following
- Semnale watch/skip
- Like, comentarii + răspunsuri, share, bookmark
- Follow/unfollow, cereri pentru cont privat
- Nu mă interesează
- Căutare de bază (username, hashtag)
- Discover minim

**Acceptanță:**

- Following arată doar clipurile celor urmăriți
- Like-ul e idempotent și actualizează contorul
- Comentariul respectă `whoCanComment`
- Block ascunde conținutul în ambele sensuri
- Feed-ul are empty/error/offline
- Guest poate vedea For You public, nu poate like

---

## Etapa 5 — Moderare și siguranță

**Dependențe:** Etapa 3; ideal în paralel cu finalul Etapei 4.

**Livrabile:**

- Rekognition pe video și copertă
- Filtru text comentarii/caption
- Raportare
- Coadă internă minimă (poate fi UI simplu intern, nu neapărat în app-ul public)
- Sancțiuni progresive + notice în app
- Contestație
- Restricted mode
- Fingerprint copyright + block global sunet
- SLA: critic/CSAM/siguranță 1 h; copyright/sunete 24 h; standard 48 h; apeluri 72 h

**Acceptanță:**

- Un clip flagged nu apare în For You până la decizie
- Raportul creează caz
- Sancțiunea de upload blochează `POST /uploads`
- Apelul se poate trimite o singură dată
- Utilizatorul vede motivul pe categorii, nu scorurile brute Rekognition
- Un sunet blocat global nu mai poate fi folosit; preview-ul de pe pagină se oprește

---

## Etapa 6 — Mesaje și notificări

**Dependențe:** Etapa 2 și 4 (follow/block).

**Livrabile:**

- DM 1:1, cereri, citit, typing
- Politica `whoCanDm`
- WebSocket realtime
- Inbox notificări in-app
- Push FCM pe categorii
- Quiet hours

**Acceptanță:**

- Mesajul ajunge realtime când ambii sunt online
- Cererea nu apare în primary până la accept
- Block închide DM
- Push respectă toggle-ul de categorie
- Notificările de securitate nu pot fi oprite

---

## Etapa 7 — Confidențialitate, țări și setări complete

**Dependențe:** Etapele 2–6 pentru exportul datelor existente.

**Livrabile:**

- Banner + jurnal consimțământ pe regimul țării
- Matrice `country_policies` + seed
- Inventarul complet din `02-settings-spec.md`
- Export date
- Ștergere cont cu grație și anonimizare
- Restricții adolescenți 16–17
- Pagini legale versionate pe locale + țară/regim
- i18n EN + RO complet pe modulele livrate

**Acceptanță:**

- Schimbarea unui consimțământ scrie `consent_events`
- Exportul conține profil, clipuri metadata, comentarii, setări, consimțăminte
- Ștergerea face contul inaccesibil imediat și finalizează după grație
- Minorul nu poate seta DM `everyone`
- Setările server se sincronizează între două dispozitive

---

## Etapa 8 — Transfer de urmăritori

**Dependențe:** Etapa 2, 6, 7.

**Livrabile:**

- Flux verificare sursă + destinație
- Fan-out notificări individuale
- Accept / decline / expire / cancel
- Audit trail
- Status pentru owner
- Includere în export GDPR

**Acceptanță:**

- Fără ambele verificări, `start` eșuează
- Niciun follow nu se mută fără accept
- Expirarea lasă follow-ul la sursă
- Anularea e permisă cât transferul e în așteptare și oprește invitațiile pending
- Invitațiile expiră în 14 zile
- Un cont nu poate porni mai mult de 1 transfer la 6 luni
- Fiecare item are status și eveniment de audit
- Un urmăritor blocat este `skipped`, nu notificat inutil

---

## Etapa 9 — LIVE

**Dependențe:** Etapa 5 și 6. Eligibilitate confirmată: 18+, telefon verificat, 30 zile, 1.000 urmăritori.

**Livrabile:**

- IVS ingest + playback
- Setup, host, viewer, summary
- Chat WS, slow mode, mute
- Moderatori
- Replay opțional
- Eligibilitate server-side

**Acceptanță:**

- Host sub 18, fără telefon verificat, sub 30 zile sau sub 1.000 urmăritori nu primește stream key
- Viewer vede stream și chat
- Host poate încheia; viewerii primesc `live.ended`
- Mesajele filtrate nu apar
- LIVE-ul unui user blocat nu e recomandat

---

## Etapa 10 — Portofel și cadouri

**Dependențe:** Etapa 9 pentru cadouri LIVE; ledger poate începe în paralel după Etapa 2.

**Livrabile:**

- Pachete Google Play confirmate + coins care nu expiră
- Ledger coins/diamonds, split 50/50
- Catalog cadouri + animație
- PIN retragere + MFA obligatoriu
- Sumsub KYC + sancțiuni; Stripe Connect payout
- Formular fiscal, AML, payout doar țări vendor + validate juridic
- Hold și reconciliere

**Acceptanță:**

- Același purchase token nu creditează de două ori
- Cadoul scade coins și crește diamonds atomic
- Soldul nu poate deveni negativ
- Istoricul arată `balance_after`
- Sub 18 ani portofelul e blocat
- Retragerea fără KYC, tax profile, screening clear, PIN, MFA sau țară `available` e respinsă
- Țările `waitlist`/`restricted`/`blocked` nu pot retrage

---

## Etapa 11 — Puncte

**Dependențe:** Etapa 4 (semnale) și 7 (anti-abuz + GDPR).

**Livrabile:**

- Check-in, reguli, plafoane zilnice
- Catalog recompense
- Ledger puncte
- Clawback la abuz

**Acceptanță:**

- Check-in dublu în aceeași zi nu acordă puncte de două ori
- Plafonul zilnic e respectat
- Redeem scade soldul și creează redemption
- Conturile noi cu pattern de fermă sunt flag-uite

---

## Etapa 12 — Chamey Studio

**Dependențe:** Etapa 4, 9, 10.

**Livrabile:**

- Overview, analytics clip, listă conținut
- Programare postări
- Istoric LIVE
- Ecran monetizare
- Inbox comentarii creator

**Acceptanță:**

- Metricile Studio coincid cu agregatele, nu cu count live pe `watch_events` brut
- Un clip programat se publică la ora setată
- Creatorul vede motivul respingerii
- Datele altui creator nu sunt accesibile

---

## Etapa 13 — Hardening și lansare

**Dependențe:** Etapele 1–12. Prima lansare publică include LIVE, portofel complet, upload 1 h, „Folosește sunetul”, i18n EN/RO și compliance pe țări. Launch blockers 5–6 trebuie închise cu contabilul și juristul înainte de store public.

**Livrabile:**

- Teste de încărcare feed/upload
- Play Console listing (`app.chamey.android`), privacy form, content rating, țări de distribuție
- Runbook incidente
- Backup restore drill
- Revizie costuri vs `06`
- Moderare umană cu SLA pe severitate (1 h / 24 h / 48 h / 72 h)
- Pen test de bază / checklist OWASP MASVS

**Acceptanță:**

- Crash-free sessions țintă stabilită
- p95 feed < 400 ms în staging load test (țintă de ajustat)
- DLQ-urile au alarme
- Restore Aurora testat
- Politica de confidențialitate publicată și legată în app
- Checklist store complet

---

## Dependențe între module

```mermaid
flowchart LR
  E1[Etapa 1 Fundație] --> E2[Etapa 2 Conturi]
  E2 --> E3[Etapa 3 Upload]
  E3 --> E4[Etapa 4 Feed]
  E3 --> E5[Etapa 5 Moderare]
  E4 --> E5
  E2 --> E6[Etapa 6 DM/Notificări]
  E4 --> E6
  E6 --> E7[Etapa 7 GDPR/Setări]
  E5 --> E7
  E7 --> E8[Etapa 8 Transfer]
  E5 --> E9[Etapa 9 LIVE]
  E6 --> E9
  E9 --> E10[Etapa 10 Portofel]
  E4 --> E11[Etapa 11 Puncte]
  E7 --> E11
  E4 --> E12[Etapa 12 Studio]
  E9 --> E12
  E10 --> E12
  E8 --> E13[Etapa 13 Lansare]
  E10 --> E13
  E11 --> E13
  E12 --> E13
```

---

## Scope prima lansare publică [CONFIRMAT]

Prima lansare include Etapele 1–13: social video, upload 8 min / 1 h, „Folosește sunetul”, LIVE, portofel complet cu payout, puncte, transfer urmăritori, Studio, moderare, confidențialitate globală, compliance pe țări, Subtitrări vii, viteză redare, Cadru curat și descărcare cu semn Chamey.

Nu există variantă de lansare fără LIVE sau fără portofel.

Post-lansare, realist: Oglindă/Citat (14), Ziua/Cadre (15), Lentile (16), Redistribuie/Serii (17), well-being (18), LIVE extins (19), Raft (20), Semnal (21), Web (22). Shop, Ads și AR avansat nu intră în ziua 1. Vezi `10-tiktok-parity-matrix.md`.

---

## Definiție comună „gata”

O etapă e gata când:

1. Livrabilele există pe `staging`
2. Criteriile de acceptanță sunt verificate
3. Ecranele noi au loading/empty/error/offline
4. Endpoint-urile noi au rate limit și erori în envelope
5. Nu s-au introdus secrete în repo
6. Documentația `/docs` e actualizată dacă s-a schimbat contractul
7. Etapa 1 nu începe fără „Aprobat”
