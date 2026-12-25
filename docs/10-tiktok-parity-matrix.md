# 10 — Matrice de paritate: funcții publice TikTok vs specificația Chamey

Comparație între funcțiile **publice** TikTok, așa cum apar în documentația și ghidurile publice din 2026, și specificația Chamey din Etapa 0. Chamey nu copiază identitatea vizuală TikTok. Unde o funcție lipsea, a fost **adăugată în documentație** cu nume, UX și reguli proprii.

Disponibilitatea TikTok variază după țară, vârstă, tip de cont și versiune de app. Matricea descrie funcția publică, nu o garanție că e activă peste tot.

Statusuri:

- **Inclusă** — deja specificată în `/docs` înainte de această matrice
- **Parțială** — există un fragment (flag, setare, ecran incomplet), nu fluxul complet
- **Lipsă → Adăugată** — nu era specificată; acum e proiectată cu identitate Chamey

Etapele 1–13 sunt lansarea v1. Etapele 14–22 sunt post-lansare. Poarta „Aprobat” rămâne înainte de Etapa 1.

---

## 1. Rezumat numeric

| Status | Număr de rânduri |
| --- | --- |
| Inclusă | 27 |
| Parțială | 6 |
| Lipsă → Adăugată | 31 |
| **Total funcții comparate** | **64** |

Funcțiile deja incluse acoperă nucleul social: cont, feed, upload, sunete, LIVE, portofel, DM, moderare, GDPR, transfer urmăritori. Golurile mari erau formatele derivate (Oglindă, Citat, Ziua, Cadre), comerțul, reclamele și o parte din uneltele de vizionare și well-being.

---

## 2. Tabel de paritate

| Funcție | Status | Etapă | Dependențe |
| --- | --- | --- | --- |
| Cont email/parolă, verificare, resetare — **Cont Chamey** | Inclusă | 2 | Cognito, SES |
| Vârstă 16+ app / 18+ portofel — **Poartă de vârstă** | Inclusă | 2, 7 | `country_policies` |
| Feed vertical For You / Following — **Flux Chamey** | Inclusă | 4 | ranking euristic, CloudFront |
| Like, comentarii, răspunsuri — **Aprecieri și discuții** | Inclusă | 4 | Aurora, moderare text |
| Follow / unfollow, cont privat | Inclusă | 4 | social graph |
| Share link / sistem Android — **Trimite** | Inclusă | 4 | deep link; domeniul încă deschis |
| Salvare / bookmark — **Păstrate** | Inclusă | 4 | `video_bookmarks` |
| Profil, bio, grid, editare | Inclusă | 2 | S3 avatar |
| Upload cameră 8 min / import 1 h | Inclusă | 3 | S3 multipart, MediaConvert, CloudFront |
| Editor de bază: trim, text, viteză | Inclusă | 3 | client Compose |
| Folosește sunetul, favorite, trim, mixer | Inclusă | 3 | worker audio, fingerprint |
| Drafturi locale | Inclusă | 3 | storage local |
| Căutare useri, clipuri, sunete, hashtag — **Caută** | Parțială | 4 | trgm acum; OpenSearch ulterior |
| Discover / trending — **În trend** | Parțială | 4 | agregate, moderare |
| Hashtag pages | Inclusă | 4 | `hashtags` |
| Nu mă interesează | Inclusă | 4 | `feed_negative_signals` |
| DM 1:1, cereri, citit, typing | Inclusă | 6 | API Gateway WebSocket, Redis |
| Notificări push + in-app | Inclusă | 6 | SNS, FCM |
| LIVE host/view, chat, cadouri, moderatori | Inclusă | 9 | IVS, wallet, eligibilitate |
| Portofel coins, diamonds, payout | Inclusă | 10 | Play Billing, Stripe Connect, Sumsub |
| Puncte / loialitate | Inclusă | 11 | ledger puncte |
| Chamey Studio analytics, programări | Inclusă | 12 | agregate |
| Moderare Rekognition, rapoarte, apeluri, SLA | Inclusă | 5 | Rekognition, coadă umană |
| GDPR / privacy global, export, ștergere | Inclusă | 7 | job-uri privacy |
| Transfer urmăritori cu accept explicit | Inclusă | 8 | notificări, audit |
| Setări complete, i18n EN+RO | Inclusă | 7 | catalog i18n |
| Blocare, raportare, mute | Inclusă | 4, 5 | `blocks`, `reports` |
| Copyright audio, fără muzică nelicențiată | Inclusă | 3, 5 | fingerprint vendor |
| Duet TikTok — **Oglindă** (reacție alăturată) | Lipsă → Adăugată | 14 | permisiune autor, MediaConvert layout, moderare dublă |
| Stitch TikTok — **Citat** (fragment + continuare) | Lipsă → Adăugată | 14 | permisiune autor, limită fragment, copyright |
| Stories 24h — **Ziua** | Lipsă → Adăugată | 15 | TTL 24h, S3 lifecycle, privacy |
| Photo Mode / carusel — **Cadre** | Lipsă → Adăugată | 15 | S3 imagini, Rekognition Image, sunet |
| Filtre cameră de bază | Parțială | 3 | deja menționate ca filtre de culoare |
| Efecte & AR — **Lentile** | Lipsă → Adăugată | 16 | SDK cameră; AR avansat după v1 |
| Green screen / fundal | Lipsă → Adăugată | 16 | segmentare on-device |
| Auto captions — **Subtitrări vii** | Parțială | 5 | AWS Transcribe EN+RO; editare creator |
| Traducere subtitrări | Lipsă → Adăugată | 16 | Transcribe + traducere; opțional |
| Shop — **Raft** | Lipsă → Adăugată | 20 | merchant, checkout, TVA, consumer law |
| Ads & Boost — **Semnal** | Lipsă → Adăugată | 21 | GDPR/DSA, 18+, facturare, „Sponsorizat” |
| Repost — **Redistribuie** | Lipsă → Adăugată | 17 | graf social, notificări |
| Playlist / colecții — **Serii** | Lipsă → Adăugată | 17 | profil, playback secvențial |
| LIVE multi-guest — **Scenă comună** | Parțială | 19 | IVS Real-Time; v1 are doar flag guest off |
| LIVE battles — **Duel LIVE** | Lipsă → Adăugată | 19 | IVS, cadouri, moderare |
| Abonamente creatori — **Cerc** | Lipsă → Adăugată | 19 | Play subscriptions, 18+, payout |
| Playback speed | Lipsă → Adăugată | 4 | player ExoPlayer |
| Clear mode — **Cadru curat** | Lipsă → Adăugată | 4 | player overlay |
| Picture-in-Picture — **Fereastră plutitoare** | Lipsă → Adăugată | 17 | Android PiP |
| Screen time — **Timp în Chamey** | Lipsă → Adăugată | 18 | setări, minori 60 min implicit |
| Family controls — **Legătură familie** | Lipsă → Adăugată | 18 | cont părinte, legal minori |
| Download cu watermark — **Descărcare cu semn Chamey** | Parțială | 4 | MediaConvert overlay; setarea există |
| Restricted mode | Inclusă | 5 | maturity |
| Well-being dashboard | Lipsă → Adăugată | 18 | agregate locale + server |
| Text-to-speech — **Voce din text** | Lipsă → Adăugată | 16 | TTS on-device sau Polly |
| Web player | Lipsă → Adăugată | 22 | domeniu, CloudFront, auth web |
| Studio Web | Lipsă → Adăugată | 22 | același API Studio |
| Nearby / local feed | Lipsă → Adăugată | 17 | locație opțională, privacy |
| Friends / mutual feed — **Cunoscuți** | Lipsă → Adăugată | 17 | follow reciproc |
| Q&A / reply with video | Lipsă → Adăugată | 14 | comentariu video, moderare |
| Add Yours / prompt — **Rândul tău** | Lipsă → Adăugată | 15 | prompt pe clip, lanț de răspunsuri |
| Series plătite — **Sezon** | Lipsă → Adăugată | 19 | wallet, 18+ |
| LIVE captions | Lipsă → Adăugată | 16 | Transcribe streaming, IVS |
| Cast to TV | Lipsă → Adăugată | 22 | Chromecast; după player stabil |
| Multiple accounts pe device | Lipsă → Adăugată | 18 | sesiuni Cognito locale |
| Creator marketplace / brand deals | Lipsă → Adăugată | 21 | după Semnal; legal ads |

---

## 3. Identitate Chamey pentru funcțiile adăugate

### Oglindă (în loc de Duet) — Etapa 14

Reacție **alăturată**: clipul sursă și răspunsul rulează în același cadru, stânga/dreapta sau sus/jos, ales de autorul Oglinzii. Nu se numește Duet în UI.

Reguli:

- Autorul sursei poate opri Oglinda per clip și implicit din setări.
- Cont privat: doar urmăritori aprobați.
- Ambele piste trec prin moderare; dacă sursa e eliminată, Oglinda se restricționează.
- Atribuire vizibilă: „Oglindă cu @autor”.

### Citat (în loc de Stitch) — Etapa 14

Preia un fragment de **maximum 5 secunde** dintr-un clip care permite citarea, apoi înregistrarea proprie continuă pe tot ecranul. Fragmentul e marcat vizual ca citat, cu link la sursă.

Reguli:

- Permisiune separată de Oglindă.
- Fragmentul nu poate fi doar muzică protejată extrasă din sursă.
- Dacă sursa dispare, Citatul rămâne, dar linkul arată „sursă indisponibilă”.

### Ziua (în loc de Stories) — Etapa 15

Postare efemeră **24 de ore**: foto, clip scurt sau text pe fundal Chamey. Inel jad pe avatar, nu inelul altei aplicații. Opțional **Cerc apropiat**. După 24 h dispare din tray; autorul poate salva în **Amintiri** pe profil.

### Cadre (în loc de Photo Mode) — Etapa 15

Postare cu **1–20 imagini**, swipe orizontal, sunet opțional din „Folosește sunetul”. Intră în același feed, cu indicator de cadre. Moderare Rekognition Image pe fiecare cadru.

### Lentile — Etapa 16

Filtre de culoare, beauty ușor off implicit, efecte Chamey, fundal / green screen, ajustări expunere. AR avansat și efecte comunitare vin după un catalog intern mic. Fără marketplace de efecte la lansarea Lentilelor.

### Subtitrări vii — Etapa 5 (v1)

AWS Transcribe pe audio, EN + RO, editabile de creator înainte sau după publicare. Viewer-ul le poate porni din setări. Traducerea opțională e Etapa 16. Accesibilitate: contrast, mărime, TalkBack.

### Raft — Etapa 20

Catalog produse, etichetă pe clip / Cadre / LIVE, checkout, comision creator. Disponibil doar în țările cu e-commerce validat. TVA și protecția consumatorului: `09-country-compliance.md`.

### Semnal — Etapa 21

**Boost** pentru propriile postări și **reclame** pentru advertiseri. Targetare doar 18+ pentru ads personalizate; fără targetare pe minori. Etichetă obligatorie **„Sponsorizat”**. Consimțământ GDPR/DSA. Facturare separată de coins.

### Alte nume

| TikTok public | Nume Chamey | Etapă |
| --- | --- | --- |
| Repost | Redistribuie | 17 |
| Playlists | Serii | 17 |
| Multi-guest | Scenă comună | 19 |
| LIVE Match | Duel LIVE | 19 |
| Subscriptions | Cerc | 19 |
| Clear Mode | Cadru curat | 4 |
| PiP | Fereastră plutitoare | 17 |
| Screen time | Timp în Chamey | 18 |
| Family Pairing | Legătură familie | 18 |
| Download | Descărcare cu semn Chamey | 4 |
| TTS | Voce din text | 16 |
| Web / Studio web | Chamey Web / Studio Web | 22 |
| Friends feed | Cunoscuți | 17 |
| Add Yours | Rândul tău | 15 |

---

## 4. Ce intră în v1 și ce nu

**v1 (Etape 1–13), deja confirmat plus completări mici de player:**

- tot nucleul Inclus
- Subtitrări vii (Transcribe) — necesar pentru accesibilitate
- viteză redare, Cadru curat, descărcare cu semn Chamey
- Caută și În trend la nivel de lansare, nu la scara TikTok

**Post-lansare:**

- 14: Oglindă, Citat, răspuns video
- 15: Ziua, Cadre, Rândul tău
- 16: Lentile, traducere subtitrări, LIVE captions, Voce din text
- 17: Redistribuie, Serii, Fereastră plutitoare, Cunoscuți, feed local
- 18: Timp în Chamey, Legătură familie, conturi multiple
- 19: Scenă comună, Duel LIVE, Cerc, Sezon
- 20: Raft
- 21: Semnal
- 22: Chamey Web, Studio Web, Cast

LIVE, portofelul și „Folosește sunetul” rămân în v1.

---

## 5. Ce NU poate fi egalat la lansare

Chamey nu poate egala în ziua 1 infrastructura și ecosistemul TikTok. Diferențele de mai jos sunt structurale.

### 5.1 Algoritmul de recomandare la cold-start

TikTok are ani de semnale, grafic social dens și modele antrenate pe volume uriașe. Chamey pornește cu ranking euristic: interese, engagement, recency, follow, „Nu mă interesează”.

**Strategie:** For You onest, Following util, onboarding de interese, feedback rapid. Model ML doar după ce există date proprii, nu un „For You” care pretinde aceeași precizie.

### 5.2 Catalog global de muzică licențiată

TikTok are acorduri cu casele majore. Chamey a confirmat: fără muzică protejată fără licență. v1 = sunet original + refolosire cu opt-out + fingerprint.

**Strategie:** bibliotecă licențiată doar după contracte. Până atunci, sunetul original e produsul, nu un catalog comercial.

### 5.3 Ecosistem comunitar de efecte AR

TikTok Effect House are mii de efecte făcute de comunitate. Chamey nu are acest ecosistem.

**Strategie:** Lentile interne în Etapa 16; SDK comunitar doar după moderare și review de efecte.

### 5.4 Rețea globală Shop, merchant și fulfillment

TikTok Shop are selleri, logistică, retururi și plăți locale în multe țări. Chamey nu are merchant network.

**Strategie:** Raft în Etapa 20, întâi catalog + checkout într-un număr mic de țări validate juridic. Fără promisiune de livrare globală.

### 5.5 Cerere globală de advertiseri

TikTok Ads are self-serve, agenții și inventar mare. Un ads manager fără cerere nu umple feed-ul.

**Strategie:** Semnal în Etapa 21, după retenție. La început Boost pentru creatori și advertiseri direcți, cu etichetă Sponsorizat.

### 5.6 Moderare umană 24/7 în zeci de limbi

TikTok are operațiuni globale. Chamey are SLA pe severitate și EN+RO la start.

**Strategie:** automat + coadă umană + SLA critic 1 h. Limbile noi se adaugă odată cu i18n, nu se pretinde acoperire 24/7 globală în ziua 1.

### 5.7 Codec, CDN și playback la scară de miliarde

TikTok optimizează encode, cache și QoE la scară pe care Chamey nu o are.

**Strategie:** HLS/DASH, CloudFront global, data saver, măsurare stall/startup. Optimizarea fină vine după trafic real.

### 5.8 Graf social și densitate de creatori

Multe funcții TikTok (Oglindă, Citat, Redistribuie, Cunoscuți) au valoare doar cu masă critică.

**Strategie:** lansare cu nucleu solid; formatele derivate după ce există clipuri și creatori de citat.

### 5.9 LIVE la scară și discovery LIVE

TikTok LIVE are discovery, gifting matur și evenimente globale.

**Strategie:** LIVE v1 cu eligibilitate strictă, chat, cadouri, moderatori. Scenă comună și Duel LIVE după ce IVS și moderarea LIVE sunt stabile.

### 5.10 Încredere, brand safety și sales ads

Advertiserii cer măsurare, brand safety și istoric.

**Strategie:** fără ads în v1. Semnal doar cu inventar brand-safe, etichetare și raportare.

---

## 6. Ce nu urmărim să clonăm

- Numele Duet, Stitch, Stories, For You ca brand vizual TikTok — folosim Oglindă, Citat, Ziua, Flux.
- UI alb-negru cu cyan/magenta.
- Catalog muzical nelicențiat.
- Targetare ads pe minori.
- Shop fără reguli de consumator și TVA.

Paritatea urmărită este de **capacitate publică**, cu identitate Chamey.
