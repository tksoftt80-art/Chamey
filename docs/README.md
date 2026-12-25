# Chamey — Documentație Etapa 0

Acest folder conține specificația de produs și tehnică pentru **Chamey**, aplicație mobilă Android de video scurt. Documentele de aici sunt sursa de adevăr pentru Etapa 1 și etapele următoare. Nu există încă implementare de aplicație, backend sau infrastructură.

## Cum se citesc documentele

1. Începe cu acest index.
2. Citește [întrebările deschise](./08-open-questions.md) înainte de orice decizie de implementare.
3. Folosește specificația pe ecrane și setările ca bază pentru UX.
4. Folosește schema bazei de date, API-ul și arhitectura AWS ca bază pentru backend.
5. Urmează [planul pe etape](./07-roadmap.md) pentru ordine, dependențe și criterii de acceptanță.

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
| [08-open-questions.md](./08-open-questions.md) | Decizii lipsă, grupate pe categorii, cu opțiuni recomandate |

## Viziune produs

Chamey este o platformă de video scurt în care oamenii descoperă, creează și urmăresc creatori. Experiența principală este un feed vertical de clipuri, completat de profiluri, interacțiuni sociale, mesaje, LIVE, unelte pentru creatori, portofel (monede și diamante) și un sistem de puncte.

Identitatea vizuală este originală: paletă „cameleon” (cerneală, jad, ambră, iris), tipografie proprie de produs și componente Jetpack Compose dedicate. Fluxurile familiare de video scurt (feed vertical, gesturi, LIVE) rămân recunoscute ca pattern de interacțiune; aspectul, tonul și denumirile sunt ale Chamey.

## Stack țintă (Etapa 1+)

| Strat | Tehnologie |
| --- | --- |
| Mobil | Android, Kotlin, Jetpack Compose, Material 3 ca bază de componente, temă Chamey |
| Identitate | Amazon Cognito (User Pool + Identity Pool unde e necesar) |
| API | Amazon API Gateway (REST + WebSocket) + AWS Lambda |
| Date | Amazon Aurora PostgreSQL |
| Media | Amazon S3, AWS Elemental MediaConvert, Amazon CloudFront |
| Moderare media | Amazon Rekognition + filtre text proprii |
| LIVE | Amazon IVS (Interactive Video Service) + chat WebSocket |
| Evenimente | Amazon EventBridge, Amazon SQS, Amazon SNS |
| Push | Amazon SNS Mobile Push + Firebase Cloud Messaging (FCM) pe Android |
| Email | Amazon SES |
| Cache / sesiuni / prezență | Amazon ElastiCache (Redis) |
| Căutare | Amazon OpenSearch Service (sau OpenSearch Serverless) |
| Secrete | AWS Secrets Manager, AWS KMS |
| Observabilitate | Amazon CloudWatch, AWS X-Ray, AWS WAF |

Regiunea recomandată pentru datele utilizatorilor din UE/România: **eu-central-1 (Frankfurt)**, cu CloudFront global pentru livrarea media. Decizia finală de regiune este listată în întrebările deschise.

## Module acoperite

1. Conturi — înregistrare, autentificare, verificare email, resetare parolă, sesiuni/dispozitive
2. Feed — For You / Following, redare, semnale de recomandare, „Nu mă interesează”
3. Upload — captură/import, editare de bază, copertă, descriere, hashtag-uri, vizibilitate, S3, MediaConvert, Rekognition
4. Profil — profil propriu și al altora, bio, contoare, tab-uri, editare
5. Interacțiuni — like, comentarii, share, bookmark, follow, blocare, raportare
6. Mesaje — DM 1:1, cereri, citit/typing, cine îmi poate scrie
7. Notificări — push + in-app, categorii, inclusiv transferul de urmăritori
8. LIVE — pornire/vizionare, chat, cadouri, moderatori, eligibilitate
9. Chamey Studio — analytics, clipuri, programare, performanță LIVE, monetizare
10. Portofel — coins (achiziție și cheltuire) și diamonds (acumulare, conversie, retragere)
11. Puncte — acumulare, folosire, limite anti-abuz
12. Setări complete — toate secțiunile din inventarul de setări
13. Moderare — automată, raportări, coadă umană, sancțiuni, apeluri
14. GDPR — temeiuri, consimțământ, export, ștergere, minori, jurnal
15. Transfer de urmăritori — verificare duală, notificare individuală, acceptare explicită, expirare, audit, GDPR

## Convenții de documentație

- Limba documentelor: română.
- Identificatorii tehnici (tabele, endpoint-uri, evenimente, token-uri de design) rămân în engleză, pentru consistență cu implementarea.
- Stările de ecran obligatorii: **loading**, **empty**, **error**, **offline**, plus starea de succes/conținut.
- Orice acțiune care modifică date personale, bani virtuali, urmăriri sau conținut public are audit trail.
- Valorile implicite din setări sunt cele propuse pentru lansare; proprietarul le poate schimba înainte de Etapa 1.
- Unde o decizie lipsește, documentul marchează **[DESCHIS]** și trimite la `08-open-questions.md`.

## Principii de produs

- **Consimțământ explicit.** Urmărirea nu se mută fără acceptarea urmăritorului. Marketingul, personalizarea avansată și analitica neesențială cer consimțământ.
- **Siguranță înainte de viralitate.** Conținutul nou trece prin verificare automată; conținutul sensibil sau raportat ajunge în coada umană.
- **Ledger, nu sold mutabil.** Monedele, diamantele și punctele se modifică doar prin înregistrări de tranzacție.
- **Minimizare date.** Colectăm doar ce e necesar pentru funcție, securitate, legal și (cu consimțământ) personalizare.
- **Offline onest.** Aplicația arată clar ce e cache local și ce necesită rețea; acțiunile eșuate se pot reîncerca.

## Ce nu este în Etapa 0

- Cod Kotlin, Lambda, Terraform, CDK sau orice alt artefact de implementare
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
| Întrebări deschise | Livrat în Etapa 0 — necesită răspuns înainte de Etapa 1 |
