# 01 — Specificația pe ecrane

Documentul descrie toate ecranele aplicației Android Chamey, fluxurile de navigare, acțiunile, validările și stările. Identificatorii de ecran (`SCR-*`) sunt stabili și se folosesc în API, analytics și teste de acceptanță.

## 1. Convenții

### 1.1 Stări obligatorii

Fiecare ecran care încarcă date de la server implementează:

| Stare | Comportament |
| --- | --- |
| **loading** | Skeleton sau indicator Chamey; acțiunile distructive sunt dezactivate |
| **empty** | Ilustrație + titlu + explicație + CTA relevant |
| **error** | Mesaj clar, cauză dacă e cunoscută, buton „Reîncearcă” |
| **offline** | Banner persistent „Fără conexiune”; conținutul din cache rămâne vizibil dacă există; acțiunile de scriere sunt puse în coadă locală sau blocate, după tip |
| **success** | Conținutul principal |

Ecranele de formular adaugă: **idle**, **validating**, **submitting**, **submit_error**, **submit_success**.

### 1.2 Navigare globală

Bara de jos (când utilizatorul este autentificat și nu e într-un flux imersiv):

1. **Acasă** — feed
2. **Descoperă** — căutare, hashtag-uri, sunete, LIVE-uri
3. **Creează** — buton central, deschide camera / import
4. **Mesaje** — inbox DM + cereri
5. **Profil** — profilul propriu

LIVE-ul în vizionare, camera, editorul și player-ul pe tot ecranul ascund bara de jos.

Deep link-uri:

- `chamey://video/{videoId}`
- `chamey://user/{username}`
- `chamey://live/{liveId}`
- `chamey://hashtag/{tag}`
- `chamey://sound/{soundId}`
- `chamey://inbox`
- `chamey://notifications`
- `chamey://wallet`
- `chamey://follower-transfer/{transferId}`
- `chamey://settings/{section}`

### 1.3 Reguli comune de validare

- Username: 3–24 caractere, `[a-z0-9._]`, fără punct la început/sfârșit, fără două puncte consecutive, unic case-insensitive.
- Parolă: minimum 10 caractere, cel puțin o literă și o cifră; verificare împotriva listelor de parole compromise (Cognito + politică Chamey).
- Email: format valid, normalizat lowercase.
- Bio: maximum 160 caractere.
- Descriere clip: maximum 2.200 caractere.
- Comentariu: 1–500 caractere.
- Mesaj DM: 1–2.000 caractere (text); media separat.
- Hashtag: 2–50 caractere, fără spații.
- Video filmat în aplicație: maximum **8 minute** (480.000 ms).
- Video încărcat din telefon: maximum **1 oră** (3.600.000 ms) și maximum **8 GB**.
- Upload import / fișiere ≥ 16 MB: **multipart reluabil** S3.
- UI: toate textele vin din catalog i18n; limbi de start **EN + RO**.

### 1.4 Acces

| Nivel | Semnificație |
| --- | --- |
| Guest | Poate vedea feed public limitat, profiluri publice, clipuri publice; like/comentariu/follow cer cont |
| Auth | Utilizator autentificat, email verificat pentru acțiuni sociale și upload |
| Creator | Auth + eligibilitate Studio (orice cont poate intra în Studio de bază; monetizarea cere 18+ și politici de țară) |
| LiveHost | Auth + 18+ + reguli de eligibilitate LIVE |
| WalletUser | Auth + 18+ + `wallet_availability = available` pe țara de politică |
| ModeratorApp | Rol intern, nu ecran în aplicația publică (consolă separată, în afara acestui document de ecrane mobile, menționată doar ca destinație a rapoartelor) |

---

## 2. Pornire, onboarding, conturi

### SCR-SPLASH — Splash

- **Scop:** inițializare, verificare sesiune, remote config, temă, locale (EN/RO sau fallback EN), `policy_country`.
- **Navigare:** sesiune validă → SCR-FEED-HOME; sesiune lipsă → SCR-WELCOME; sesiune expirată → SCR-LOGIN cu mesaj.
- **Stări:** loading (logo + progress discret); error (eșec config critic → retry); offline (dacă există sesiune cache, intră în feed offline; altfel ecran offline cu retry).

### SCR-WELCOME — Bun venit

- **Conținut:** logo Chamey, slogan, „Creează cont”, „Autentificare”, „Continuă ca vizitator”.
- **Linkuri:** Termeni, Confidențialitate, Cookie-uri/consimțământ.
- **Validări:** înainte de guest, se afișează bannerul de consimțământ dacă nu există o decizie salvată.

### SCR-COUNTRY-GATE — Țară și disponibilitate

- **Câmp:** țara de reședință (listă ISO), precompletată din semnalele dispozitivului, editabilă.
- **Efect:** încarcă `country_policies`; dacă `app_access = blocked`, ecran de indisponibilitate.
- **Stări:** loading politici; error retry; țară nesusținută.

### SCR-CONSENT — Consimțământ confidențialitate (primă lansare)

- **Acțiuni:** Accept toate, Doar necesare, Personalizează. În regim CCPA/CPRA apare și „Do Not Sell or Share”.
- **Categorii:** necesare (mereu on), funcționale, analitice, personalizare feed avansată, marketing.
- **Texte:** pachet legal pe `locale` + `privacy_regime` (GDPR UE/SEE, UK GDPR, CCPA/CPRA, LGPD etc.).
- **Stări:** submitting la salvare; error dacă salvarea eșuează — se reîncearcă, nu se continuă cu tracking neesențial.
- **Navigare:** după salvare → ecranul anterior sau Welcome.

### SCR-AGE-GATE — Confirmare vârstă

- **Câmp:** data nașterii.
- **Reguli [CONFIRMAT]:** prag global **16+** pentru aplicație, ridicat dinamic dacă `country_policies.min_app_age` e mai mare. Sub prag — blocare. De la prag până la 17 — cont adolescent cu restricții. **18+** — cont standard, singurul care poate accesa portofelul.
- **Validări:** dată validă, nu în viitor, vârstă plauzibilă (< 120).
- **Stări:** error de validare inline.

### SCR-SIGNUP — Înregistrare

- **Câmpuri:** prenume, nume, username, email, parolă, confirmare parolă, țară (dacă nu e deja setată), bifă Termeni + Confidențialitate pe pachetul țării (obligatorie), bifă marketing (opțională, nebifată).
- **Acțiuni:** Continuă, Autentificare, Arată/ascunde parola.
- **Validări:** toate câmpurile obligatorii; username disponibil (debounce 400 ms); email nefolosit; parolele coincid; parolele respectă politica; Termenii acceptați.
- **Stări:** checking_username; username_taken; email_taken; submitting; error rețea; success → SCR-VERIFY-EMAIL.
- **Offline:** submit blocat, banner offline.

### SCR-VERIFY-EMAIL — Verificare email

- **Conținut:** email mascat, câmp cod 6 cifre, „Retrimite codul” (cooldown 60 s), „Schimbă emailul”.
- **Validări:** 6 cifre; cod expirat; prea multe încercări.
- **Stări:** submitting; invalid_code; expired; locked_temporarily; success → SCR-ONBOARD-INTERESTS.
- **Notă:** până la verificare, utilizatorul poate vedea feed-ul, dar nu poate posta, comenta, trimite DM sau porni LIVE.

### SCR-LOGIN — Autentificare

- **Câmpuri:** email sau username, parolă.
- **Acțiuni:** Intră, Am uitat parola, Creează cont.
- **Validări:** câmpuri goale; credențiale greșite (mesaj generic, fără a dezvălui dacă emailul există); cont blocat; email neverificat → SCR-VERIFY-EMAIL.
- **Stări:** submitting; error; success → SCR-FEED-HOME sau deep link.
- **Securitate:** după 5 eșecuri, CAPTCHA / challenge Cognito; dispozitiv nou poate cere confirmare.

### SCR-FORGOT — Resetare parolă (cerere)

- **Câmp:** email.
- **Comportament:** răspuns identic indiferent dacă emailul există („Dacă există un cont, am trimis un cod”).
- **Success:** → SCR-RESET-PASSWORD.

### SCR-RESET-PASSWORD — Resetare parolă (confirmare)

- **Câmpuri:** cod, parolă nouă, confirmare.
- **Success:** toate sesiunile vechi sunt invalidate; → SCR-LOGIN cu mesaj.

### SCR-ONBOARD-INTERESTS — Interese inițiale

- **Conținut:** grid de categorii (dans, umor, muzică, sport, gătit, educație, gaming, animale, călătorii, frumusețe, DIY, știri — listă configurabilă).
- **Acțiuni:** selectează minimum 3 sau „Sari peste”.
- **Impact:** semnale inițiale pentru For You; se pot schimba din Setări → Preferințe conținut.

### SCR-ONBOARD-FOLLOW — Sugestii de urmărire

- **Conținut:** creatori sugerați, follow rapid.
- **Acțiuni:** Urmărește, Sari peste, Continuă.
- **Empty:** dacă nu există sugestii, trece automat mai departe.

### SCR-PERMISSIONS — Permisiuni

- **Cereri contextuale:** notificări (după primul follow sau primul mesaj), cameră/microfon (la Creează), galerie (la import).
- Nu se cer toate la primul start.

### SCR-SESSIONS — Dispozitive și sesiuni

- **Locație:** Setări → Securitate → Sesiuni.
- **Conținut:** dispozitiv curent, listă sesiuni (model, OS, oraș aproximativ, ultima activitate).
- **Acțiuni:** Deconectează sesiunea, Deconectează toate celelalte.
- **Empty:** doar dispozitivul curent.
- **Error/offline:** listă cache + banner; revocarea cere rețea.

---

## 3. Feed

### SCR-FEED-HOME — Feed principal

- **Tab-uri sus:** For You, Following. Ultimul tab folosit se reține local.
- **Player:** un clip pe ecran, swipe vertical, autoplay, loop pe clipurile scurte, tap = pauză/play, dublu-tap = like, long-press = meniu (Nu mă interesează, Raportează, Salvează, Copiază link, Cadru curat, Viteză, Descărcare dacă e permisă). Streaming adaptiv HLS (DASH ca alternativă) din CloudFront. Clipurile lungi (până la 1 oră) au scrubber și nu fac loop automat.
- **Viteză redare (v1):** 0.5x / 1x / 1.5x / 2x, ținută pe sesiune.
- **Cadru curat (v1):** ascunde overlay-ul; long-press din nou îl readuce.
- **Subtitrări vii (v1):** overlay dacă există track; stil din setări.
- **Sponsorizat:** dacă un clip e promovat după Etapa 21, eticheta e obligatorie. În v1 nu există ads.
- **Overlay:** avatar creator, username, follow, descriere expandabilă, hashtag-uri, badge sunet (titlu + autor original, tap → `SCR-SOUND` sau cameră cu sunet preselectat), like, comentarii, bookmark, share, cadou (dacă e activ).
- Dacă sunetul e blocat global sau autorul a interzis refolosirea: badge-ul rămâne vizibil pe clipurile deja publicate, dar „Folosește sunetul” e dezactivat. Dacă moderarea a cerut mute, clipul se redă fără pista acelui sunet.
- **Gesturi:** swipe stânga pe clip → profil creator; swipe dreapta → înapoi dacă s-a venit din alt ecran.
- **Prefetch:** următoarele 2–3 clipuri pe Wi-Fi; 1 pe date mobile (configurabil în Setări → Stocare).
- **Semnale trimise (batch):** impression, watch_time, completion, rewatch, skip < 2s, like, comment, share, follow, not_interested, profile_open.
- **Loading:** skeleton full-screen pe primul clip.
- **Empty Following:** „Urmărește creatori ca să vezi clipurile lor aici” + CTA Descoperă.
- **Empty For You:** rar; fallback la clipuri populare + mesaj.
- **Error:** retry pe ecran.
- **Offline:** redă clipurile deja descărcate; dacă nu există cache, empty offline.
- **Guest:** For You public; Following cere login.

### SCR-FEED-COMMENTS — Comentarii (bottom sheet)

- **Conținut:** listă comentarii, sortare Top / Noi, răspunsuri pliate, composer.
- **Acțiuni:** like comentariu, răspunde, raportează, șterge (propriu sau creatorul clipului), pin (creator).
- **Validări:** 1–500 caractere; filtru text; rate limit.
- **Empty:** „Fii primul care comentează”.
- **Loading:** skeleton listă.
- **Offline:** citește cache; trimiterea e blocată sau în coadă cu status „în așteptare”.

### SCR-FEED-SHARE — Share

- **Opțiuni:** copiază link, share sistem Android, trimite în DM, alte aplicații.
- **Restricții:** clip privat sau followers-only — share extern dezactivat sau link care cere acces.

### SCR-NOT-INTERESTED — Nu mă interesează

- **Opțiuni:** acest clip, acest creator, acest hashtag, acest sunet.
- **Efect:** clipul iese din feed imediat; semnal către ranking; confirmare discretă cu Undo 5 s.

### SCR-SOUND — Pagină sunet

- **Conținut:** copertă/waveform, titlu, autor original (avatar + username, link spre profil), contor clipuri care folosesc sunetul, player preview, „Adaugă la favorite”, buton principal **„Folosește sunetul”**, grid de clipuri.
- **Sortare/filtrare grid:** Populare / Noi; filtru după creator opțional.
- **Folosește sunetul:** deschide `SCR-CAMERA` cu sunetul preîncărcat. Dacă sunetul e `reuse_disabled`, `blocked` sau copyright `blocked`, butonul e dezactivat cu motiv.
- **Favorite:** toggle; starea se vede și în selectorul din cameră.
- **Raportare:** copyright, conținut abuziv, altul.
- **Sunet indisponibil:** pagină cu mesaj, fără preview, fără CTA de folosire.
- **Empty grid:** „Niciun clip cu acest sunet”.
- **Loading/error/offline:** preview din cache dacă există; folosirea cere rețea.

### SCR-SOUND-FAVORITES — Sunete favorite

- **Locație:** Profil → Favorite → Sunete, și acces rapid din selectorul camerei.
- **Acțiuni:** play preview, Folosește sunetul, elimină din favorite.
- **Empty:** „Nu ai sunete favorite”.

### SCR-SOUND-PICKER — Selector sunete

- **Intrare:** cameră sau editor.
- **Tab-uri:** Pentru tine, Favorite, Recente, Căutare.
- **Rând:** titlu, autor, durată, preview, favorite.
- Sunetele blocate sau cu refolosire interzisă nu apar, exceptând sunetul deja atașat unui draft existent.

### SCR-SOUND-TRIM — Tăiere fragment

- Waveform, handle start/end, durată selectată, preview loop pe fragment.
- Fragmentul nu poate depăși durata clipului; minim 1 s.
- **Validări:** start < end; în limitele sunetului.

### SCR-SOUND-MIXER — Mixer volum

- Două slidere: volum sunet clip (original) și volum sunet ales, 0–100.
- Preview live. Implicit: original 100 dacă nu e sunet ales; dacă e sunet ales, original 0 și sunet ales 100, ambele editabile.

### SCR-SOUND-REUSE-OFF — Refolosire dezactivată

- Mesaj când utilizatorul încearcă „Folosește sunetul” după opt-out sau block.
- Clipurile deja publicate rămân vizibile; utilizările noi sunt blocate.

### SCR-HASHTAG — Pagină hashtag

- Similar cu sunet: număr de clipuri, grid, follow hashtag (opțional, **[DESCHIS]** Q-PROD-04).

---

## 4. Descoperă și căutare

### SCR-DISCOVER — Descoperă

- **Secțiuni:** bară căutare, LIVE-uri active, hashtag-uri în trend, sunete, creatori, categorii.
- **Loading/empty/error/offline:** per secțiune, nu pe tot ecranul.

### SCR-SEARCH — Căutare

- **Tab-uri:** Top, Utilizatori, Clipuri, LIVE, Hashtag-uri, Sunete.
- **Istoric local** + ștergere istoric.
- **Validări:** query 1–80 caractere.
- **Empty:** „Niciun rezultat pentru «…»”.
- **Offline:** doar istoric local; rezultate indisponibile.

### SCR-SEARCH-USER-ROW — rând utilizator

- Avatar, username, nume, follow/unfollow, badge LIVE dacă e cazul.

---

## 5. Upload și creare

### SCR-CREATE-ENTRY — Intrare creare

- **Opțiuni:** Filmează, Importă din galerie, Drafturi, LIVE (dacă eligibil).
- **Permisiuni:** cameră, microfon, galerie — cerute aici.

### SCR-CAMERA — Cameră

- **Controale:** flip cameră, flash, timer 3/10 s, viteză 0.5x–3x, durată max **8 minute** [CONFIRMAT], selector 15 s / 60 s / 3 min / 8 min, filtre de culoare de bază, grilă, beauty ușor (off implicit), selector sunet.
- **Sunet preselectat:** dacă s-a venit din `SCR-SOUND` sau din player, sunetul e deja încărcat; la Record pornește sincronizat de la fragmentul ales (implicit începutul). Căștile sunt recomandate ca să nu intre playback-ul în microfon; utilizatorul poate păstra și sunetul original al camerei din mixer.
- **Acțiuni:** înregistrează, oprește, șterge ultimul segment, continuă, schimbă/taie sunetul, închide (confirmare dacă există material).
- **Stări:** permission_denied (CTA către setările Android), recording, paused, sound_loading, sound_unavailable, error cameră.

### SCR-IMPORT — Import galerie

- **Conținut:** grid video, multi-select pentru concatenare simplă, durată totală.
- **Validări [CONFIRMAT]:** format suportat (mp4, mov, webm), durată ≤ **1 oră**, fișier ≤ **8 GB**, rezoluție minimă 480p recomandată. Peste limite: mesaj clar cu durata/mărimea detectată.
- **Empty:** „Niciun video în galerie”.
- **Permission denied:** explicație + buton setări.

### SCR-EDITOR — Editor de bază

- **Funcții:** trim, split, șterge segment, selector sunet + favorite, trim fragment sunet, mixer volum original vs sunet ales, text overlay, stickere simple, filtre, viteză pe segment, crop/rotate.
- **Acțiuni:** Înapoi (salvează draft automat), Continuă.
- **Draft:** salvare locală automată la fiecare modificare majoră.

### SCR-COVER — Copertă

- **Acțiuni:** alege cadru din timeline, import imagine, crop 9:16.
- **Validări:** imagine minim 720×1280 recomandat; Rekognition pe copertă la upload.

### SCR-PUBLISH — Publicare

- **Câmpuri:** descriere, hashtag-uri (autocomplete), mențiuni, copertă, vizibilitate (Public, Doar urmăritori, Privat), permite comentarii, permite **Oglindă**, permite **Citat**, permite descărcare, **permite altora să folosească sunetul original al acestui clip** (implicit din setarea de cont), programare (Studio / creator), locație opțională (off implicit).
- Oglindă și Citat au UI în Etapa 14; flag-urile se salvează din v1 ca default off până atunci, ca să nu apară CTA moarte.
- Dacă fingerprint-ul găsește muzică protejată fără licență, publicarea e blocată sau clipul e mutat până la decizie; vezi `SCR-SOUND-COPYRIGHT`.
- **Acțiuni:** Publică, Salvează draft, Programează.
- **Validări:** video prezent; descriere ≤ 2.200; max 30 hashtag-uri; programare în viitor, max 30 zile.
- **Flux upload:**
  1. Client cere sesiune de upload. Sub 16 MB se poate folosi PUT pre-signed; importurile și fișierele ≥ 16 MB folosesc **multipart reluabil**.
  2. Upload direct în S3 pe părți; progres pe parte și total; pauză / reluare după kill app sau pierdere rețea.
  3. Confirmare upload (complete multipart).
  4. Backend pornește în fundal MediaConvert (HLS + DASH) + Rekognition.
  5. Clipul apare ca „În procesare” pe profil; utilizatorul poate părăsi ecranul.
  6. Notificare când procesarea și moderarea automată s-au încheiat.
- **Stări:** uploading (procent, pauză/reluare/anulare), processing (procent job dacă e disponibil), published, rejected_auto (motiv generic + detalii în notificări), error (retry fără re-editare dacă S3 a reușit; resume dacă multipart e incomplet).
- **Offline:** draft local; upload-ul se reia la reconectare din părțile deja urcate.

### SCR-UPLOAD-PROGRESS — Progres global

- Banner sau ecran mic cu job-urile active (upload multipart + procesare fundal); tap → detaliu cu părți urcate, ETA orientativ, anulare.

### SCR-DRAFTS — Drafturi

- **Locație:** Profil → tab Drafturi și Creează → Drafturi.
- **Acțiuni:** deschide, șterge, publică.
- **Empty:** „Nu ai drafturi”.
- **Stocare:** local + sync cloud opțional (**[DESCHIS]** Q-PROD-06).

---

## 6. Profil

### SCR-PROFILE-SELF — Profil propriu

- **Header:** avatar, username, nume, bio, link, contoare (urmăritori, urmăriri, aprecieri), Editează profil, Setări, Portofel, Studio.
- **Tab-uri:** Clipuri, Drafturi, Favorite (clipuri + sunete), Aprecieri (Aprecierile pot fi private — vezi setări).
- **Grid:** thumbnail, views, badge procesare/respins/programat.
- **Empty clipuri:** „Postează primul tău clip” + CTA.
- **Loading/error/offline:** skeleton header + grid; cache profil.

### SCR-PROFILE-OTHER — Profil alt utilizator

- **Acțiuni:** Urmărește / Urmărit / Cerere trimisă (cont privat), Mesaj, Share profil, Mai mult (blochează, raportează, copiază link).
- **Cont privat neurmărit:** grid ascuns, mesaj „Acest cont este privat”.
- **Cont blocat:** ecran dedicat „Nu poți vedea acest profil”.
- **Utilizator inexistent / șters:** empty „Cont indisponibil”.

### SCR-PROFILE-EDIT — Editare profil

- **Câmpuri:** avatar (foto/galerie, crop), username (cooldown 14 zile), nume afișat, bio, link (doar https, domenii permise), gen (opțional, nedezvăluit implicit), dată naștere (neschimbabilă după verificare, sau cu suport).
- **Validări:** username; link URL; bio 160.
- **Stări:** submitting; username_taken; cooldown_active.

### SCR-FOLLOW-LIST — Urmăritori / Urmăriri

- **Tab-uri:** Urmăritori, Urmăriri.
- **Căutare în listă.**
- **Acțiuni:** follow/unfollow, remove follower (pe lista proprie).
- **Empty:** mesaje distincte.
- **Confidențialitate:** listele pot fi ascunse — vezi setări.

### SCR-AVATAR-VIEW — Avatar mărit

- Vizualizare, share, raportare imagine.

---

## 7. Interacțiuni

Interacțiunile apar pe feed, profil, comentarii și notificări. Ecrane dedicate:

### SCR-LIKES-LIST — Cine a apreciat

- Vizibil pentru creator; alții văd doar dacă setarea o permite.
- **Empty/offline:** standard.

### SCR-REPORT — Raportare (sheet comun)

- **Ținte:** clip, comentariu, utilizator, mesaj, LIVE, sunet (copyright sau conținut abuziv).
- **Motive:** spam, nuditate, violență, ură, hărțuire, dezinformare, proprietate intelectuală, pericol minori, automutilare, fraudă, altul + detalii.
- **Validări:** motiv obligatoriu; detalii max 500.
- **Success:** „Am primit raportarea” + opțiune de blocare.
- **Rate limit:** max N rapoarte / oră.

### SCR-BLOCK-CONFIRM — Confirmare blocare

- Explică efectele: nu vă mai vedeți conținutul, nu vă puteți scrie, follow-urile se elimină.
- **Acțiuni:** Blochează, Anulează.

### SCR-SHARE-SHEET — deja descris la feed; reutilizat.

---

## 8. Mesaje

### SCR-INBOX — Inbox

- **Tab-uri:** Principale, Cereri.
- **Rând:** avatar, nume, preview, oră, unread badge, typing dacă e activ.
- **Acțiuni:** swipe mute, șterge conversație (local + server pentru utilizator), marchează citit.
- **Empty principale:** „Niciun mesaj încă”.
- **Empty cereri:** „Nicio cerere”.
- **Loading/error/offline:** listă cache; trimiterea nouă cere rețea.

### SCR-DM-THREAD — Conversație 1:1

- **Conținut:** bule, timestamp, status trimis/livrat/citit, indicator typing.
- **Composer:** text, emoji, clip partajat, imagine (dacă permis).
- **Acțiuni header:** profil, mute, raportare, blocare, ștergere conversație.
- **Reguli:** dacă destinatarul acceptă mesaje doar de la urmăritori / nimeni, composer-ul e înlocuit cu explicație.
- **Cerere:** primul mesaj către cineva care nu te urmărește și are „cereri” active merge în Cereri; destinatarul Acceptă / Refuză / Blochează.
- **Validări:** lungime, filtru text, rate limit, media scanată.
- **Offline:** mesajele noi apar ca „în așteptare” și se retrimit.

### SCR-DM-REQUEST — Cerere de mesaj

- Preview conversație + Acceptă, Refuză, Blochează, Raportează.
- Refuzul nu notifică expeditorul cu motiv.

### SCR-DM-SETTINGS-SHORTCUT — Cine îmi poate scrie

- Scurtătură către setarea din Confidențialitate: Toți, Urmăritori, Prieteni (follow reciproc), Nimeni.

---

## 9. Notificări

### SCR-NOTIF-INBOX — Notificări in-app

- **Filtre:** Toate, Like-uri, Comentarii, Urmăritori, Mențiuni, LIVE, Sistem, Transfer urmăritori.
- **Rând:** avatar, text, thumbnail clip, timp, unread.
- **Tap:** deep link către țintă.
- **Empty:** „Nicio notificare”.
- **Loading/error/offline:** cache + banner.

### SCR-NOTIF-FOLLOWER-TRANSFER — Invitație transfer urmăritor

- **Conținut:** cont sursă, cont destinație, motiv afișat de inițiator (opțional), data expirării, ce se întâmplă dacă accepți / refuzi / ignori.
- **Acțiuni:** Acceptă (mută follow-ul), Rămâi la contul sursă, Refuză.
- **Reguli UI:** niciun buton preselectat; Acceptă cere confirmare secundară.
- **Stări:** pending, accepted, declined, expired, cancelled, source_unavailable.
- **GDPR:** link către explicația prelucrării.

### SCR-NOTIF-SYSTEM — Detaliu notificare sistem

- Moderare, securitate, portofel, GDPR, Studio.

---

## 10. LIVE

### SCR-LIVE-ELIGIBILITY — Eligibilitate

- Afișează condițiile **[CONFIRMAT]:** **18+**, **telefon verificat**, **cont de minimum 30 de zile**, **minimum 1.000 urmăritori**, fără sancțiuni active, țară cu app allowed.
- Dacă e neeligibil: listă condiții bifate/nebifate.

### SCR-LIVE-SETUP — Pregătire LIVE

- **Câmpuri:** titlu, copertă, categorie, cine poate comenta, cadouri on/off, moderatori (max N).
- **Preview cameră.**
- **Acțiuni:** Pornește LIVE.
- **Validări:** titlu 1–80; permisiuni cameră/microfon; eligibilitate re-verificată server-side.

### SCR-LIVE-HOST — Transmisiune gazdă

- **UI:** preview, durată, spectatori, like-uri LIVE, chat, cadouri, moderatori, încheiere.
- **Acțiuni:** mute mic, flip cameră, pin comentariu, mute user, blochează user, adaugă moderator, oprește LIVE (confirmare).
- **Stări:** connecting, live, reconnecting, ended, error_ingest.

### SCR-LIVE-VIEWER — Vizionare LIVE

- Player, titlu, gazdă, follow, spectatori, chat, like-uri (tap-uri inimioare), cadouri (doar 18+ și portofel disponibil), share, raportare, ieșire.
- **Swipe vertical:** următorul LIVE recomandat.
- **Stări:** loading stream, live, host_ended, kicked, geo_blocked, error.

### SCR-LIVE-CHAT — Chat LIVE (overlay + sheet)

- Mesaje, sistem (X a trimis cadou), moderare.
- **Validări:** 1–200 caractere; slow mode; filtru; mute.

### SCR-LIVE-GIFTS — Catalog cadouri

- Grid cadouri cu preț în coins, sold curent, cumpără coins dacă sold insuficient.
- Sub 18 ani sau țară fără portofel: catalog vizibil opțional, trimiterea blocată cu explicație.
- **Confirmare** la cadouri scumpe (prag configurabil).
- **Success:** animație + mesaj în chat.

### SCR-LIVE-MODERATORS — Moderatori LIVE

- Caută urmăritori, adaugă/elimină, permisiuni (mute, block, pin, delete chat).

### SCR-LIVE-SUMMARY-HOST — Rezumat după LIVE

- Durată, spectatori unici, peak, like-uri, cadouri, diamante estimate, follow-eri noi, replay dacă e activ.

### SCR-LIVE-ENDED-VIEWER — LIVE încheiat

- Mesaj, follow, replay dacă există, alte LIVE-uri.

---

## 11. Chamey Studio

### SCR-STUDIO-HOME — Acasă Studio

- Carduri: vizualizări 7 zile, urmăritori noi, venit estimat, LIVE-uri recente, clipuri în procesare.
- **Empty creator nou:** ghid „Publică primul clip”.

### SCR-STUDIO-ANALYTICS — Statistici

- Interval: 7 / 28 / 60 zile.
- Metrici: views, watch time, completion rate, reach, like, comentarii, share, follow din clip, surse trafic (For You, Following, profil, căutare, share).
- Grafice + tabel pe clip.
- **Offline:** ultimele date cache cu timestamp.

### SCR-STUDIO-CONTENT — Gestionare clipuri

- Listă/grid cu filtre: publicat, procesare, respins, programat, privat.
- Acțiuni: editează descriere/vizibilitate, șterge, vezi motiv respingere, promovează (dacă există).

### SCR-STUDIO-SCHEDULE — Programare postări

- Calendar + listă.
- Creare: alege draft/video procesat, dată/oră, fus orar.
- **Validări:** viitor, max 30 zile, max N programări active.

### SCR-STUDIO-LIVE — Performanță LIVE

- Istoric sesiuni, metrici, cadouri, replay-uri.

### SCR-STUDIO-MONETIZATION — Monetizare

- Status eligibilitate diamante, sold, prag retragere, istoric, KYC status.
- CTA: Completează KYC, Retrage, Vezi portofel.

### SCR-STUDIO-COMMENTS — Comentarii pe clipurile mele

- Inbox comentarii, filtre nerăspunse, răspuns rapid, ștergere, raportare.

---

## 12. Portofel

### SCR-WALLET-HOME — Portofel

- Disponibil în prima lansare [CONFIRMAT].
- Gate: 18+, KYC/AML/sancțiuni după acțiune, `wallet_availability`.
- Sold coins, sold diamonds (dacă e creator), puncte (scurtătură), istoric recent.
- CTA: Cumpără coins, Retrage diamonds, Vezi puncte.
- Sub 18: `SCR-WALLET-AGE-BLOCK`. Țară restricted/blocked: `SCR-WALLET-PAYOUT-UNAVAILABLE` sau portofel indisponibil.

### SCR-WALLET-BUY — Cumpără coins

- Pachete IAP Google Play [CONFIRMAT ca model de lansare]: 70 / 350+15 / 700+50 / 1.400+150 / 3.500+500 / 7.000+1.200 coins, preț de referință 0,99 / 4,99 / 9,99 / 19,99 / 49,99 / 99,99 EUR, localizat de Play.
- Monedele cumpărate **nu expiră**.
- Doar 18+ și țară cu portofel disponibil.
- **Flux:** selectează pachet → Google Play Billing → confirmare server → credit ledger.
- **Stări:** pending_store, pending_server, success, cancelled, error, already_processed (idempotent).
- **Offline:** blocat.

### SCR-WALLET-HISTORY — Istoric tranzacții

- Filtre: coins, diamonds, retrageri, cadouri, ajustări.
- Rând: tip, sumă, sold după, dată, status.

### SCR-WALLET-WITHDRAW — Retragere diamonds

- Condiții: 18+, KYC Sumsub aprobat, formular fiscal complet, screening sancțiuni `clear`, fără caz AML deschis, țară `payout_availability = available`, prag minim, hold, metodă Stripe Connect, **PIN de retragere**, **MFA**.
- Dacă PIN-ul nu există: `SCR-WALLET-PIN-SETUP` înainte de sumă.
- Câmpuri: sumă, metodă, PIN, challenge MFA, confirmare; afișează brut, reținere, net.
- Dacă payout e `waitlist`/`restricted`: `SCR-WALLET-PAYOUT-UNAVAILABLE`.
- **Stări:** submitted, in_review, aml_hold, sanctions_hold, paid, rejected, pin_locked.

### SCR-WALLET-PIN-SETUP — Creare PIN retragere

- PIN 6 cifre + confirmare. Nu se acceptă secvențe triviale (000000, 123456).
- După creare, retragerea cere PIN + MFA.

### SCR-WALLET-PIN-RESET — Resetare PIN

- Re-auth parolă + MFA + cod email. Sesiunile de retragere în curs se invalidează.
- Brute-force: 5 eșecuri → lock 15 min; 10 eșecuri → lock 24 h + alertă email/push.

### SCR-WALLET-KYC — Verificare identitate creator

- Flux Sumsub: date legale, document, selfie/liveness dacă nivelul o cere.
- Explicație de confidențialitate pe regimul țării + temei legal.
- **Stări:** not_started, pending, approved, rejected, needs_more_info.

### SCR-WALLET-TAX — Formular fiscal creator

- Rezidență fiscală, identificator fiscal, tip persoană.
- Necesar înainte de prima retragere.
- **Stări:** incomplete, submitted, verified, rejected.

### SCR-WALLET-AGE-BLOCK — Portofel indisponibil sub 18

- Explicație: portofelul, cadourile plătite și retragerea cer 18+.

### SCR-WALLET-PAYOUT-UNAVAILABLE — Retragere indisponibilă în țară

- Afișează statusul `waitlist` / `restricted` / `blocked` și ce rămâne disponibil (istoric, acumulare dacă e permisă).

### SCR-SANCTIONS-HOLD — Verificare sancțiuni în curs

- Mesaj neutru, fără detalii de listă; payout și uneori portofel înghețate până la review.

### SCR-GIFT-SENT-DETAIL — Detaliu cadou

- Din istoric sau din LIVE summary.

---

## 13. Puncte

### SCR-POINTS-HOME — Puncte Chamey

- Sold, nivel/loialitate, cum câștigi, cum folosești, expirare dacă există.
- Istoric acumulări și cheltuieli.

### SCR-POINTS-EARN — Cum câștigi

- Reguli: check-in zilnic, vizionare calificată, publicare, interacțiuni autentice, invitații (dacă există). Limite zilnice vizibile.

### SCR-POINTS-REDEEM — Recompense

- Catalog: boost cosmetic, badge, reducere coins (dacă e permis), alte recompense.
- **Validări:** sold suficient, stoc, limită per user.
- **Empty catalog:** „Recompensele revin curând”.

### SCR-POINTS-HISTORY — Istoric puncte

- Similar cu istoricul de portofel, ledger separat.

---

## 14. Setări (hub + ecrane)

Hub-ul și fiecare secțiune sunt ecrane. Inventarul complet al controalelor este în `02-settings-spec.md`. Aici sunt ecranele și stările.

### SCR-SETTINGS-HOME — Setări

- Listă secțiuni: Cont, Securitate, Confidențialitate, Notificări, Preferințe conținut, Portofel & plăți, LIVE, Chamey Studio, Accesibilitate, Limbă, Țară și politici, Stocare & cache, Date personale, Suport & legal, Deconectare.

### SCR-SETTINGS-ACCOUNT — Cont

- Email, telefon (opțional), username, dată naștere (read-only), țară de politică (schimbare cu reevaluare), tip cont, dezactivare, ștergere.

### SCR-SETTINGS-SECURITY — Securitate

- Schimbă parola, sesiuni, alerte login, MFA opțional pe cont (TOTP), dispozitive de încredere.
- MFA devine obligatoriu înainte de prima retragere.

### SCR-SETTINGS-PRIVACY — Confidențialitate

- Cont privat, cine poate comenta, cine poate scrie, cine vede listele, cine vede aprecierile, descărcări, duet, **permite altora să folosească sunetul meu original**, sugestii, status activitate, blocări.

### SCR-SETTINGS-BLOCKED — Conturi blocate

- Listă, deblochează.
- **Empty:** „Niciun cont blocat”.

### SCR-SETTINGS-NOTIFICATIONS — Notificări

- Master push, categorii, ore liniștite, sunet/vibrație.

### SCR-SETTINGS-CONTENT — Preferințe conținut

- Interese, limbi preferate, mod restricționat, cuvinte filtrate, reset For You.

### SCR-SETTINGS-WALLET — Portofel & plăți

- Istoric, metode Stripe Connect, status KYC Sumsub / AML / taxe, disponibilitate payout pe țară, chitanțe coins, PIN retragere (creare/reset), MFA pentru retrageri.

### SCR-SETTINGS-LIVE — LIVE

- Default cadouri, cine poate comenta, moderatori salvați, replay, notificări când urmăresc LIVE.

### SCR-SETTINGS-STUDIO — Preferințe Studio

- Email rapoarte, fus orar programări, watermark descărcare.

### SCR-SETTINGS-A11Y — Accesibilitate

- Reduce motion, contrast, subtitrări, text mai mare (respectă setarea sistem), haptic.

### SCR-SETTINGS-LANGUAGE — Limbă

- Limba aplicației: English, Română (listă extensibilă fără update de schemă). Implicit: limba sistemului dacă e suportată, altfel English.
- Schimbarea limbii reîncarcă UI, iar notificările și emailurile ulterioare folosesc noul locale.

### SCR-SETTINGS-COUNTRY — Țară și politici

- Țara de politică, regimul de confidențialitate, vârsta minimă aplicabilă, status portofel/payout.
- Link către documentele legale ale țării/regimului.

### SCR-SETTINGS-STORAGE — Stocare & cache

- Spațiu folosit, șterge cache, calitate redare, prefetch, descărcări offline (dacă există).

### SCR-SETTINGS-DATA — Date personale

- Consimțăminte pe regimul țării, export date, ștergere cont, jurnal cereri, Do Not Sell/Share.

### SCR-SETTINGS-SUPPORT — Suport & legal

- Centru ajutor, contact, raportează problemă, Termeni, Confidențialitate, Ghid comunitate — toate pe locale + țară —, licențe open source, versiune app.

### SCR-CHANGE-PASSWORD — Schimbă parola

- Parolă curentă, nouă, confirmare. Success: alte sesiuni invalidate opțional (toggle implicit on).

### SCR-CHANGE-EMAIL — Schimbă email

- Parolă, email nou, verificare cod pe noul email, notificare pe vechiul email.

### SCR-DELETE-ACCOUNT — Ștergere cont

- Explicație consecințe (clipuri, sold, diamante, follow-eri), perioadă de grație (**[DESCHIS]** Q-LEG-03), re-autentificare, confirmare tastată „ȘTERGE”.
- Sold coins/diamonds: flux de avertizare; retragere recomandată înainte.

### SCR-EXPORT-DATA — Export date

- Cerere, status (pending, ready, expired), download link cu expirare.
- O cerere activă odată.

### SCR-CONSENT-MANAGE — Gestionează consimțămintele

- Aceleași categorii ca la prima lansare; salvarea actualizează jurnalul.

---

## 15. Moderare (experiența utilizatorului)

Consola internă de moderare nu face parte din aplicația publică. Utilizatorul vede:

### SCR-MOD-NOTICE — Conținut eliminat / restricționat

- Motiv pe categorii, data, ce poți face, link Apel.

### SCR-MOD-STRIKE — Avertisment / sancțiune

- Tip sancțiune, durată, ce e restricționat (comentarii, upload, LIVE, cont), link Apel.

### SCR-MOD-APPEAL — Contestație

- Câmp explicație 20–1.000 caractere, o contestație per sancțiune.
- **Stări:** submitted, in_review, upheld, overturned.
- **Empty:** nu se aplică.

### SCR-MOD-APPEAL-STATUS — Status contestație

- Timeline simplu.

### SCR-SOUND-COPYRIGHT — Rezultat copyright sunet

- Match protejat: clipul nu se publică sau pista e mutată; motiv; contestă dacă utilizatorul deține drepturile sau are licență.
- **Stări:** scanning, clear, muted, blocked, appeal_submitted.

### SCR-SOUND-BLOCKED — Sunet blocat global

- Pagina sunetului fără preview; clipurile existente urmează politica de mute/restricție din moderare.

---

## 16. Confidențialitate / GDPR (ecrane dedicate)

Pe lângă setările de date. Aceleași ecrane servesc GDPR, UK GDPR, LGPD și celelalte regimuri; textele vin din pachetul legal.

### SCR-GDPR-DOWNLOAD-READY — Export gata

- Deep link din email/notificare; download; expirare 7 zile.

### SCR-GDPR-DELETE-PENDING — Ștergere în curs

- Cont dezactivat, countdown grație, Anulează ștergerea (login + confirmare).

### SCR-GDPR-MINOR — Cont adolescent

- Ecran informativ cu restricții: DM limitat, LIVE host interzis, portofel interzis, personalizare, descărcări.
- Adolescent = de la `min_app_age` (implicit 16) până la 17 ani.

---

## 17. Transfer de urmăritori

### SCR-FT-INTRO — Introducere

- Explică: mutarea se face doar cu acordul fiecărui urmăritor; nu se transferă automat; există termen de expirare.

### SCR-FT-START — Pornește transfer

- **Câmpuri:** username destinație, motiv opțional (max 200).
- **Validări [CONFIRMAT]:** destinație existentă, diferită de sursă, ambele conturi dovedite, fără transfer activ, sursa are urmăritori, **maximum 1 transfer la 6 luni** per cont sursă.

### SCR-FT-VERIFY-SOURCE — Verificare cont sursă

- Re-autentificare (parolă + cod email). Sesiunea curentă trebuie să fie pe contul sursă.

### SCR-FT-VERIFY-TARGET — Verificare cont destinație

- Login pe destinație pe același dispozitiv sau cod de unică folosință trimis pe emailul destinației + confirmare în sesiunea destinației.
- Ambele dovezi sunt obligatorii înainte de trimiterea notificărilor.

### SCR-FT-REVIEW — Revizuire

- Număr urmăritori eligibili, excluși (blocați, conturi șterse, minori cu restricții), dată expirare **14 zile [CONFIRMAT]**, text notificare.
- Confirmare finală.

### SCR-FT-STATUS — Status transfer (sursă și destinație)

- Contoare: notificați, acceptați, refuzați, expirați, anulați.
- Listă urmăritori cu status (vizibilă owner-ului; fără date în plus față de lista de urmăritori).
- Acțiuni: **Anulează cât timp este în așteptare** [CONFIRMAT] — oprește invitațiile pending; follow-urile deja acceptate rămân la destinație. Undo după accept rămâne **[DESCHIS]** Q-FT-03.

### SCR-FT-FOLLOWER-DECISION — deja SCR-NOTIF-FOLLOWER-TRANSFER

### SCR-FT-HISTORY — Istoric transferuri

- Transferuri inițiate sau primite, status, date.

---

## 18. Ecrane transversale

### SCR-OFFLINE-GLOBAL — Banner / pagină offline

- Banner pe ecrane cu cache; pagină full dacă nu există nimic de arătat.

### SCR-FORCE-UPDATE — Actualizare obligatorie

- Versiune minimă din remote config.

### SCR-MAINTENANCE — Mentenanță

- Mesaj, retry.

### SCR-ERROR-GENERIC — Eroare necunoscută

- Cod suport (request id), retry, contact.

### SCR-WEBVIEW-LEGAL — Document legal

- Termeni, Privacy, Community Guidelines, în WebView sau Custom Tab, cu dată versiune.

### SCR-REPORT-PROBLEM — Raportează o problemă

- Categorie, descriere, screenshot opțional, request id automat.

---

## 19. Hartă de navigare (rezumat)

```mermaid
flowchart TD
  Splash[SCR-SPLASH] --> Welcome[SCR-WELCOME]
  Splash --> Feed[SCR-FEED-HOME]
  Welcome --> Country[SCR-COUNTRY-GATE]
  Country --> Consent[SCR-CONSENT]
  Consent --> Age[SCR-AGE-GATE]
  Age --> Signup[SCR-SIGNUP]
  Age --> Login[SCR-LOGIN]
  Signup --> Verify[SCR-VERIFY-EMAIL]
  Verify --> Interests[SCR-ONBOARD-INTERESTS]
  Interests --> FollowSug[SCR-ONBOARD-FOLLOW]
  FollowSug --> Feed
  Login --> Feed
  Feed --> Comments[SCR-FEED-COMMENTS]
  Feed --> ProfileOther[SCR-PROFILE-OTHER]
  Feed --> Create[SCR-CREATE-ENTRY]
  Create --> Camera[SCR-CAMERA]
  Create --> Import[SCR-IMPORT]
  Camera --> Editor[SCR-EDITOR]
  Import --> Editor
  Editor --> Cover[SCR-COVER]
  Cover --> Publish[SCR-PUBLISH]
  Feed --> Discover[SCR-DISCOVER]
  Discover --> Search[SCR-SEARCH]
  Feed --> Inbox[SCR-INBOX]
  Inbox --> Thread[SCR-DM-THREAD]
  Feed --> ProfileSelf[SCR-PROFILE-SELF]
  ProfileSelf --> Settings[SCR-SETTINGS-HOME]
  ProfileSelf --> Studio[SCR-STUDIO-HOME]
  ProfileSelf --> Wallet[SCR-WALLET-HOME]
  Settings --> FT[SCR-FT-INTRO]
  ProfileSelf --> LiveSetup[SCR-LIVE-SETUP]
  Discover --> LiveViewer[SCR-LIVE-VIEWER]
```

---

## 20. Matrice stări pe module

| Modul | Loading | Empty | Error | Offline |
| --- | --- | --- | --- | --- |
| Conturi | splash, submit | n/a | credențiale, rețea, lock | login/signup blocate |
| Feed | skeleton player | Following gol, cache gol | retry feed | redare cache |
| Upload | progress multipart + procesare | fără drafturi / galerie goală | upload/procesare/limită 8 GB sau 1 h | draft local, resume părți, publicare amânată |
| Profil | skeleton | fără clipuri | retry | cache profil |
| Interacțiuni | sheet comments | fără comentarii | retry / rate limit | like local optimist cu reconciliere |
| Mesaje | inbox skeleton | inbox/cereri goale | retry | cache thread, send pending |
| Notificări | listă | fără notificări | retry | cache |
| LIVE | connecting | fără LIVE-uri | ingest/playback | imposibil de pornit; viewer error |
| Studio | carduri | creator nou | retry | cache analytics |
| Portofel | sold | fără tranzacții | IAP/server/KYC/AML | sold cache, cumpărare blocată |
| Compliance | politici țară | n/a | țară blocked / screening | politici cache; payout blocat |
| Puncte | sold | fără istoric | retry | cache |
| Setări | scurt | liste goale (blocări) | save failed | toggle-uri locale amânate sau blocate |
| Moderare | status | fără sancțiuni | retry | cache notice |
| GDPR | status cerere | fără cereri | retry | cereri blocate |
| Transfer | status | fără istoric | verificare eșuată | inițiere blocată |

---

## 21. Criterii de acceptanță UX (Etapa 0 → implementare)

- Fiecare `SCR-*` din acest document are rută în aplicație sau este marcat explicit ca fază ulterioară în roadmap.
- Orice ecran cu date remote are cele 4 stări: loading, empty, error, offline.
- Acțiunile distructive (ștergere clip, blocare, ștergere cont, anulare transfer, retragere) cer confirmare.
- Transferul de urmăritori nu are niciun control care să mute follow-ul fără Acceptă explicit.
- Guest-ul nu poate publica, comenta, trimite DM sau cumpăra coins.
- Filmarea se oprește la 8 minute; importul peste 1 oră sau 8 GB este respins client și server.
- Upload-ul lung se poate întrerupe și relua.
- Portofelul și payout-ul respectă 18+ și matricea de țară.
- UI-ul nu are string-uri hardcodate; EN și RO sunt complete la lansare.
- „Folosește sunetul” respectă opt-out, block global și copyright.
- Retragerea cere PIN + MFA; LIVE cere 18+, telefon, 30 zile, 1.000 urmăritori.

---

## 22. Ecrane pentru funcțiile de paritate adăugate

Identitatea, regulile și etapa fiecărei funcții sunt în `10-tiktok-parity-matrix.md`. Toate ecranele de mai jos au loading / empty / error / offline.

### SCR-MIRROR — Oglindă (Etapa 14)

- Layout alăturat, sursă + cameră, sync play, timer.
- CTA doar dacă sursa permite Oglinda.
- Publicare: atribuire „Oglindă cu @autor”.

### SCR-QUOTE — Citat (Etapa 14)

- Selector fragment max 5 s, apoi cameră pe tot ecranul.
- Preview: fragment marcat „Citat”, apoi continuarea.

### SCR-DAY-TRAY / SCR-DAY-CREATE / SCR-DAY-VIEW — Ziua (Etapa 15)

- Tray orizontal, creare foto/clip/text, vizionare 24 h, Cerc apropiat, salvare în Amintiri.
- Expirat: empty „Ziua aceasta s-a încheiat”.

### SCR-FRAMES-CREATE / SCR-FRAMES-VIEW — Cadre (Etapa 15)

- 1–20 imagini, reorder, sunet opțional, swipe în feed.

### SCR-LENSES — Lentile (Etapa 16)

- Filtre, efecte, fundal, ajustări. Beauty off implicit.

### SCR-CAPTIONS-EDIT — Subtitrări vii (Etapa 5)

- Listă cue-uri editabile, limbă EN/RO, regenerare, publicare track.
- Stări: generating, ready, failed, edited.

### SCR-SHELF-HOME / SCR-SHELF-PRODUCT / SCR-SHELF-CHECKOUT — Raft (Etapa 20)

- Catalog, produs, coș, checkout, comenzi, retur.
- Indisponibil în țara fără e-commerce validat.

### SCR-SIGNAL-BOOST / SCR-SIGNAL-ADS — Semnal (Etapa 21)

- Boost postare: buget, durată, audiență 18+ dacă e personalizat.
- Ads: creative, targeting conform, preview cu „Sponsorizat”, facturare.

### SCR-REPOST — Redistribuie (Etapa 17)

- Redistribuie către urmăritori, cu comentariu opțional. Undo.

### SCR-SERIES — Serii (Etapa 17)

- Creează serie, adaugă clipuri, redare secvențială de pe profil.

### SCR-LIVE-STAGE — Scenă comună (Etapa 19)

- Invitații guest, layout, mute/remove. Moderare LIVE se aplică.

### SCR-LIVE-DUEL — Duel LIVE (Etapa 19)

- Invitație, scor cadouri, timer, rezultat.

### SCR-CIRCLE — Cerc (Etapa 19)

- Abonament creator, beneficii, anulare. 18+.

### SCR-TIME — Timp în Chamey (Etapa 18)

- Limită zilnică, pauză, reminder seară, dashboard. Minori: 60 min implicit.

### SCR-FAMILY — Legătură familie (Etapa 18)

- Părinte leagă cont adolescent, limite, mesaje, conținut.

### SCR-WEB-GATE — Chamey Web / Studio Web (Etapa 22)

- Player și Studio în browser, același cont. Domeniul trebuie confirmat înainte.
