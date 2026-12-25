# 07 — Planul pe etape

Plan de livrare după Etapa 0. Fiecare etapă are dependențe, livrabile și criterii de acceptanță. Ordinea protejează securitatea, ledger-ul și GDPR înainte de creștere și monetizare.

Etapa 0 (acest PR) livrează doar documentația. Implementarea începe la Etapa 1, după răspunsurile la întrebările blocante din `08-open-questions.md`.

---

## Vedere de ansamblu

| Etapă | Nume | Rezultat |
| --- | --- | --- |
| 0 | Documentație | Specificații complete în `/docs` |
| 1 | Fundație | Repo, medii, CI, schelet Android, schelet AWS, Cognito |
| 2 | Conturi și profil | Signup, login, sesiuni, profil, setări de bază |
| 3 | Upload și redare | S3, MediaConvert, CloudFront, player, profil grid |
| 4 | Feed și interacțiuni | For You/Following, like, comentarii, follow, share, bookmark |
| 5 | Moderare și siguranță | Rekognition, rapoarte, sancțiuni, blocked |
| 6 | Mesaje și notificări | DM, cereri, push, inbox |
| 7 | GDPR și setări complete | consimțământ, export, ștergere, inventar setări |
| 8 | Transfer urmăritori | verificare duală, invitații, accept explicit |
| 9 | LIVE | IVS, chat, moderatori, eligibilitate |
| 10 | Portofel și cadouri | IAP, ledger, gifts, diamonds |
| 11 | Puncte | acumulare, redeem, anti-abuz |
| 12 | Chamey Studio | analytics, programări, monetizare UI |
| 13 | Hardening și lansare | performanță, cost, abuse, store listing |

Etapele 8–12 pot fi reordonate parțial după prioritatea de business, cu condiția ca 1–7 să fie stabile. Portofelul nu se lansează fără ledger și fără moderare LIVE.

---

## Etapa 0 — Documentație

**Dependențe:** niciuna.

**Livrabile:**

- `/docs/README.md` și fișierele `01`–`08`
- PR în `tksoftt80-art/Chamey`

**Acceptanță:**

- Toate cele 15 module sunt acoperite
- Nu există cod sursă adăugat
- Întrebările deschise sunt listate cu recomandări

---

## Etapa 1 — Fundație

**Dependențe:** Etapa 0 aprobată; răspunsuri la întrebările blocante (regiune AWS, vârstă minimă, durată clip, package name, domeniu).

**Livrabile:**

- Structură monorepo sau două repo-uri (Android + backend) — decizie tehnică
- Aplicație Android goală cu temă Chamey, navigare bottom bar, ecrane placeholder
- Conturi AWS `dev`/`staging`, Cognito User Pool, API Gateway health, Aurora goală
- Pipeline CI: lint, unit teste, assemble debug
- Remote config minim (`GET /v1/config`)
- Observabilitate de bază

**Acceptanță:**

- Un build Android pornește pe emulator și arată splash + welcome
- `GET /v1/health` răspunde din staging
- Nicio cheie secretă în repo
- Tema folosește token-urile din design system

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
- Guest mode limitat

**Acceptanță:**

- Un utilizator nou își verifică emailul și ajunge pe profil
- Username duplicat e respins
- Logout revocă sesiunea
- Reset parola invalidează sesiunile vechi
- Sub vârsta minimă nu se creează cont
- Ecranele au loading/error/offline

---

## Etapa 3 — Upload și redare

**Dependențe:** Etapa 2.

**Livrabile:**

- Cameră + import + editor de bază + copertă + publish form
- Pre-signed upload S3
- MediaConvert HLS + CloudFront
- Status procesare pe profil
- Player un clip, prefetch, calitate auto
- Drafturi locale

**Acceptanță:**

- Un clip de 15 s ajunge din telefon în profil, redabil prin CloudFront
- Originalul nu e public
- Upload întrerupt se poate reîncerca
- Clip peste limite e respins client + server
- Stări uploading / processing / error sunt vizibile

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

**Acceptanță:**

- Un clip flagged nu apare în For You până la decizie
- Raportul creează caz
- Sancțiunea de upload blochează `POST /uploads`
- Apelul se poate trimite o singură dată
- Utilizatorul vede motivul pe categorii, nu scorurile brute Rekognition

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

## Etapa 7 — GDPR și setări complete

**Dependențe:** Etapele 2–6 pentru exportul datelor existente.

**Livrabile:**

- Banner + jurnal consimțământ
- Inventarul complet din `02-settings-spec.md`
- Export date
- Ștergere cont cu grație și anonimizare
- Restricții minori
- Pagini legale versionate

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
- Anularea oprește invitațiile pending
- Fiecare item are status și eveniment de audit
- Un urmăritor blocat este `skipped`, nu notificat inutil

---

## Etapa 9 — LIVE

**Dependențe:** Etapa 5 și 6; eligibilitate decisă.

**Livrabile:**

- IVS ingest + playback
- Setup, host, viewer, summary
- Chat WS, slow mode, mute
- Moderatori
- Replay opțional
- Eligibilitate server-side

**Acceptanță:**

- Host neeligibil nu primește stream key
- Viewer vede stream și chat
- Host poate încheia; viewerii primesc `live.ended`
- Mesajele filtrate nu apar
- LIVE-ul unui user blocat nu e recomandat

---

## Etapa 10 — Portofel și cadouri

**Dependențe:** Etapa 9 pentru cadouri LIVE; ledger poate începe în paralel după Etapa 2.

**Livrabile:**

- Pachete Google Play + confirmare server
- Ledger coins/diamonds
- Catalog cadouri + animație
- Istoric
- KYC + retragere (sau retragere închisă până la vendor — vezi întrebări)
- Hold și reconciliere

**Acceptanță:**

- Același purchase token nu creditează de două ori
- Cadoul scade coins și crește diamonds atomic
- Soldul nu poate deveni negativ
- Istoricul arată `balance_after`
- Retragerea fără KYC e respinsă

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

**Dependențe:** etapele pe care le include scope-ul de lansare. Lansarea poate fi fără LIVE/portofel dacă business-ul alege un MVP mai mic — vezi Q-PROD-02.

**Livrabile:**

- Teste de încărcare feed/upload
- Play Console listing, privacy form, content rating
- Runbook incidente
- Backup restore drill
- Revizie costuri vs `06`
- Moderare umană cu SLA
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

## Scope MVP recomandat pentru prima lansare publică

Dacă se dorește lansare mai rapidă, MVP public poate include Etapele 1–7 + 13 redus, fără LIVE, portofel, puncte și transfer. Transferul și portofelul rămân obligatorii înainte de campanii de migrare creatori sau monetizare.

Decizia de scope MVP este **[DESCHIS]** Q-PROD-02.

---

## Definiție comună „gata”

O etapă e gata când:

1. Livrabilele există pe `staging`
2. Criteriile de acceptanță sunt verificate
3. Ecranele noi au loading/empty/error/offline
4. Endpoint-urile noi au rate limit și erori în envelope
5. Nu s-au introdus secrete în repo
6. Documentația `/docs` e actualizată dacă s-a schimbat contractul
