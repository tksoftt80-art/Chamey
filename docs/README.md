# Chamey — Documentație Etapa 0

Acest folder conține specificația de produs și tehnică pentru **Chamey**, aplicație mobilă Android de video scurt. Documentele de aici sunt sursa de adevăr pentru Etapa 1 și etapele următoare. Etapa 1 a început după „Aprobat”; implementarea stă în `android/`, `backend/` și `infra/`.

## Cum se citesc documentele

1. Începe cu acest index.
2. Citește [deciziile confirmate și întrebările rămase](./08-open-questions.md).
3. Citește [cerințele pe țări](./09-country-compliance.md) înainte de portofel, vârstă sau lansare globală.
4. Folosește specificația pe ecrane și setările ca bază pentru UX.
5. Folosește schema bazei de date, API-ul și arhitectura AWS ca bază pentru backend.
6. Urmează [planul pe etape](./07-roadmap.md) pentru ordine, dependențe și criterii de acceptanță.
7. Citește [matricea de paritate](./10-tiktok-parity-matrix.md) pentru ce e inclus, ce s-a adăugat și ce nu poate fi egalat la lansare.
8. Etapa 1 începe numai după ce proprietarul scrie explicit **„Aprobat”**.

## Index

| Fișier | Conținut |
| --- | --- |
| [01-screens-spec.md](./01-screens-spec.md) | Toate ecranele, fluxurile de navigare, acțiunile, validările și stările (loading, empty, error, offline) |
| [02-settings-spec.md](./02-settings-spec.md) | Inventarul complet al setărilor: tip control, valoare implicită, impact client/backend |
| [03-design-system.md](./03-design-system.md) | Identitate vizuală originală Chamey, token-uri, componente Compose, iconografie, motion |
| [04-database-schema.md](./04-database-schema.md) | Schema Aurora PostgreSQL, constrângeri, indexuri, partiționare, diagramă ER Mermaid |
| [05-api-spec.md](./05-api-spec.md) | API REST + WebSocket, autentificare Cognito, paginare, erori, rate limiting, endpoint-uri |
| [06-aws-architecture-and-costs.md](./06-aws-architecture-and-costs.md) | Arhitectură AWS, fluxuri principale, securitate, scalare, estimare costuri pe 3 praguri |
| [07-roadmap.md](./07-roadmap.md) | Plan pe etape, dependențe, livrabile și criterii de acceptanță |
| [08-open-questions.md](./08-open-questions.md) | Decizii confirmate și întrebări rămase deschise |
| [09-country-compliance.md](./09-country-compliance.md) | Vârstă, privacy, taxe, KYC, AML, sancțiuni și payout pe țară |
| [10-tiktok-parity-matrix.md](./10-tiktok-parity-matrix.md) | Paritate cu funcțiile publice TikTok, nume Chamey, etape, limite de lansare |
| [11-etapa-1-aws-access.md](./11-etapa-1-aws-access.md) | Pașii de acces AWS sigur pentru mediul `test` (OIDC, fără chei statice) |
| [13-design-system-2.0.md](./13-design-system-2.0.md) | Etapa 4: audit UI, identitate Chamey Nocturne, token-uri, componente, catalog intern |

## Viziune produs

Chamey este o platformă de video scurt în care oamenii descoperă, creează și urmăresc creatori. Experiența principală este un feed vertical de clipuri, completat de profiluri, interacțiuni sociale, mesaje, LIVE, unelte pentru creatori, portofel (monede și diamante) și un sistem de puncte.

Lansarea este **globală**. La start, UI, notificările și textele legale pornesc în **EN + RO**, cu arhitectură de localizare extensibilă la alte limbi și pachete legale pe țară.

Identitatea vizuală este originală: paletă „cameleon” (cerneală, jad, ambră, iris), tipografie proprie de produs și componente Jetpack Compose dedicate. Fluxurile familiare de video scurt (feed vertical, gesturi, LIVE) rămân recunoscute ca pattern de interacțiune; aspectul, tonul și denumirile sunt ale Chamey.

## Stack țintă (Etapa 1+)

| Strat | Tehnologie |
| --- | --- |
| Mobil | Android, Kotlin, Jetpack Compose, Material 3 ca bază de componente, temă Chamey; applicationId `app.chamey.android` |
| Repo / IaC | monorepo; infrastructură **AWS CDK în TypeScript** |
| Payout / KYC | Stripe Connect (payout); Sumsub (KYC + screening sancțiuni) |
| Identitate | Amazon Cognito (User Pool + Identity Pool unde e necesar) |
| API | Amazon API Gateway (REST + WebSocket) + AWS Lambda |
| Date | Amazon Aurora PostgreSQL |
| Media | Amazon S3 (multipart reluabil), AWS Elemental MediaConvert, worker audio, Amazon CloudFront; HLS + DASH; track audio separat |
| Moderare media | Amazon Rekognition + filtre text + fingerprint audio / copyright screening |
| Subtitrări | Amazon Transcribe (EN+RO), din Etapa 5 |
| LIVE | Amazon IVS (Interactive Video Service) + chat WebSocket |
| Evenimente | Amazon EventBridge, Amazon SQS, Amazon SNS |
| Push | Amazon SNS Mobile Push + Firebase Cloud Messaging (FCM) pe Android |
| Email | Amazon SES |
| Cache / sesiuni / prezență | Amazon ElastiCache (Redis) |
| Căutare | Amazon OpenSearch Service (sau OpenSearch Serverless) |
| Secrete | AWS Secrets Manager, AWS KMS |
| Observabilitate | Amazon CloudWatch, AWS X-Ray, AWS WAF |

Regiunea principală AWS: **eu-central-1 (Frankfurt)**. Livrarea media: **CloudFront global**. Contul AWS este al firmei, cu alerte de buget la **100 / 300 / 500 USD**, configurabile. Domeniul public rămâne de confirmat.

## Module acoperite

1. Conturi — înregistrare, autentificare, verificare email, resetare parolă, sesiuni/dispozitive
2. Feed — For You / Following, redare, semnale de recomandare, „Nu mă interesează”
3. Upload — filmare în app max 8 minute; import din telefon max 1 oră; multipart reluabil S3; procesare fundal MediaConvert + Rekognition + extragere sunet; streaming adaptiv HLS/DASH
3b. Sunete — „Folosește sunetul”, favorite, trim/volum, atribuire autor, opt-out refolosire, copyright screening
4. Profil — profil propriu și al altora, bio, contoare, tab-uri, editare
5. Interacțiuni — like, comentarii, share, bookmark, follow, blocare, raportare
6. Mesaje — DM 1:1, cereri, citit/typing, cine îmi poate scrie
7. Notificări — push + in-app, categorii, inclusiv transferul de urmăritori
8. LIVE — 18+, telefon verificat, cont ≥ 30 zile, ≥ 1.000 urmăritori; **în prima lansare**
9. Chamey Studio — analytics, clipuri, programare, performanță LIVE, monetizare
10. Portofel — coins (nu expiră), cadouri, diamonds, payout Stripe Connect; PIN + MFA obligatorii la retragere
11. Puncte — acumulare, folosire, limite anti-abuz
12. Setări complete — toate secțiunile din inventarul de setări
13. Moderare — automată, raportări, coadă umană, SLA pe severitate, sancțiuni, apeluri, blocare globală sunete
14. Confidențialitate globală — GDPR UE/SEE, UK GDPR, CCPA/CPRA, LGPD și alte regimuri; consimțământ, export, ștergere, vârstă 16+, jurnal
15. Transfer de urmăritori — verificare duală, expirare 14 zile, anulare cât e pending, max 1 transfer / 6 luni
16. Compliance pe țări — KYC, AML, sancțiuni, taxe, disponibilitate payout (vezi `09-country-compliance.md`)
17. Paritate funcțională — Oglindă, Citat, Ziua, Cadre, Lentile, Subtitrări vii, Raft, Semnal și restul din `10-tiktok-parity-matrix.md`

## Convenții de documentație

- Limba documentelor: română.
- Identificatorii tehnici (tabele, endpoint-uri, evenimente, token-uri de design) rămân în engleză, pentru consistență cu implementarea.
- Stările de ecran obligatorii: **loading**, **empty**, **error**, **offline**, plus starea de succes/conținut.
- Orice acțiune care modifică date personale, bani virtuali, urmăriri sau conținut public are audit trail.
- Valorile implicite din setări sunt cele propuse pentru lansare; proprietarul le poate schimba înainte de Etapa 1.
- Unde o decizie lipsește, documentul marchează **[DESCHIS]** și trimite la `08-open-questions.md`.
- Deciziile confirmate de proprietar sunt marcate **[CONFIRMAT]** în `08-open-questions.md` și sunt integrate în celelalte fișiere.

## Principii de produs

- **Consimțământ explicit.** Urmărirea nu se mută fără acceptarea urmăritorului. Marketingul, personalizarea avansată și analitica neesențială cer consimțământ.
- **Siguranță înainte de viralitate.** Conținutul nou trece prin verificare automată; conținutul sensibil sau raportat ajunge în coada umană.
- **Ledger, nu sold mutabil.** Monedele, diamantele și punctele se modifică doar prin înregistrări de tranzacție.
- **Minimizare date.** Colectăm doar ce e necesar pentru funcție, securitate, legal și (cu consimțământ) personalizare.
- **Offline onest.** Aplicația arată clar ce e cache local și ce necesită rețea; acțiunile eșuate se pot reîncerca.
- **Politică pe țară.** Vârsta, portofelul, payout-ul și textele legale urmează matricea de țară, nu o singură jurisdicție.
- **Costul nu taie scope-ul v1.** LIVE, portofelul, upload-ul de 1 oră și lansarea globală rămân în prima lansare; costurile se estimează și se alarmează.
- **Fără muzică protejată fără licență.** Sunetele originale se pot refolosi doar dacă autorul permite și fingerprint-ul nu găsește un match protejat.

## Ce nu este în Etapa 0

- Cod Kotlin, Lambda, AWS CDK sau orice alt artefact de implementare
- Conturi AWS, chei, certificate sau configurări de producție
- Asset-uri grafice finale (logo vectorial, ilustrații, sunete)
- Contracte legale semnate (ToS, Privacy Policy) — există doar cerințele de produs pe care textele legale trebuie să le acopere

## Stare

| Element | Stare |
| --- | --- |
| Specificație ecrane | Livrat în Etapa 0 |
| Inventar setări | Livrat în Etapa 0 |
| Design system | Livrat în Etapa 0 |
| Schema DB | Livrat în Etapa 0 |
| Specificație API | Livrat în Etapa 0 |
| Arhitectură AWS + costuri | Livrat în Etapa 0 |
| Roadmap | Livrat în Etapa 0 |
| Întrebări deschise | Actualizat — deciziile 2–4 și 7–10 confirmate; domeniul rămâne de confirmat; 5–6 sunt launch blockers |
| Compliance pe țări | Livrat în Etapa 0 |
| Matrice paritate TikTok | Livrat în Etapa 0 |
| Poartă Etapa 1 | Aprobat — Etapa 1 în implementare |
| Etapa 2 | Neîncepută; așteaptă aprobarea proprietarului |
