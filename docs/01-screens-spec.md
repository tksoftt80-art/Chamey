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

### 1.4 Acces

| Nivel | Semnificație |
| --- | --- |
| Guest | Poate vedea feed public limitat, profiluri publice, clipuri publice; like/comentariu/follow cer cont |
| Auth | Utilizator autentificat, email verificat pentru acțiuni sociale și upload |
| Creator | Auth + eligibilitate Studio (orice cont poate intra în Studio de bază; monetizarea cere condiții) |
| LiveHost | Auth + reguli de eligibilitate LIVE |
| ModeratorApp | Rol intern, nu ecran în aplicația publică (consolă separată, în afara acestui document de ecrane mobile, menționată doar ca destinație a rapoartelor) |

---

## 2. Pornire, onboarding, conturi

### SCR-SPLASH — Splash

- **Scop:** inițializare, verificare sesiune, remote config, temă.
- **Navigare:** sesiune validă → SCR-FEED-HOME; sesiune lipsă → SCR-WELCOME; sesiune expirată → SCR-LOGIN cu mesaj.
- **Stări:** loading (logo + progress discret); error (eșec config critic → retry); offline (dacă există sesiune cache, intră în feed offline; altfel ecran offline cu retry).

### SCR-WELCOME — Bun venit

- **Conținut:** logo Chamey, slogan, „Creează cont”, „Autentificare”, „Continuă ca vizitator”.
- **Linkuri:** Termeni, Confidențialitate, Cookie-uri/consimțământ.
- **Validări:** înainte de guest, se afișează bannerul de consimțământ dacă nu există o decizie salvată.

### SCR-CONSENT — Consimțământ GDPR (primă lansare)

- **Acțiuni:** Accept toate, Doar necesare, Personalizează.
- **Categorii:** necesare (mereu on), funcționale, analitice, personalizare feed avansată, marketing.
- **Stări:** submitting la salvare; error dacă salvarea eșuează — se reîncearcă, nu se continuă cu tracking neesențial.
- **Navigare:** după salvare → ecranul anterior sau Welcome.

### SCR-AGE-GATE — Confirmare vârstă

- **Câmp:** data nașterii.
- **Reguli:** sub 13 ani — blocare (sau vârsta minimă legală din **[DESCHIS]** Q-LEG-01); 13–17 — cont adolescent cu restricții; 18+ — cont standard.
- **Validări:** dată validă, nu în viitor, vârstă plauzibilă (< 120).
- **Stări:** error de validare inline.

### SCR-SIGNUP — Înregistrare

- **Câmpuri:** prenume, nume, username, email, parolă, confirmare parolă, bifă Termeni + Confidențialitate (obligatorie), bifă marketing (opțională, nebifată).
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
- **Player:** un clip pe ecran, swipe vertical, autoplay, loop, tap = pauză/play, dublu-tap = like, long-press = meniu (Nu mă interesează, Raportează, Salvează, Copiază link).
- **Overlay:** avatar creator, username, follow, descriere expandabilă, hashtag-uri, sunet, like, comentarii, bookmark, share, cadou (dacă e activ).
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

- **Conținut:** copertă, titlu, autor, număr de clipuri, buton „Folosește sunetul”, grid clipuri.
- **Empty/error/offline:** standard.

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

- **Controale:** flip cameră, flash, timer 3/10 s, viteză 0.5x–3x, durată max 15/60/180 s (**[DESCHIS]** Q-PROD-01), filtre de culoare de bază, grilă, beauty ușor (off implicit).
- **Acțiuni:** înregistrează, oprește, șterge ultimul segment, continuă, închide (confirmare dacă există material).
- **Stări:** permission_denied (CTA către setările Android), recording, paused, error cameră.

### SCR-IMPORT — Import galerie

- **Conținut:** grid video, multi-select pentru concatenare simplă, durată totală.
- **Validări:** format suportat (mp4, mov, webm), durată în limite, fișier ≤ limita de upload (**[DESCHIS]** Q-TECH-03), rezoluție minimă 480p recomandată.
- **Empty:** „Niciun video în galerie”.
- **Permission denied:** explicație + buton setări.

### SCR-EDITOR — Editor de bază

- **Funcții:** trim, split, șterge segment, volum original, adaugă sunet din bibliotecă, text overlay, stickere simple, filtre, viteză pe segment, crop/rotate.
- **Acțiuni:** Înapoi (salvează draft automat), Continuă.
- **Draft:** salvare locală automată la fiecare modificare majoră.

### SCR-COVER — Copertă

- **Acțiuni:** alege cadru din timeline, import imagine, crop 9:16.
- **Validări:** imagine minim 720×1280 recomandat; Rekognition pe copertă la upload.

### SCR-PUBLISH — Publicare

- **Câmpuri:** descriere, hashtag-uri (autocomplete), mențiuni, copertă, vizibilitate (Public, Doar urmăritori, Privat), permite comentarii, permite duet/remix (**[DESCHIS]** Q-PROD-05), permite descărcare, programare (Studio / creator), locație opțională (off implicit).
- **Acțiuni:** Publică, Salvează draft, Programează.
- **Validări:** video prezent; descriere ≤ 2.200; max 30 hashtag-uri; programare în viitor, max 30 zile.
- **Flux upload:**
  1. Client cere URL-uri pre-signed.
  2. Upload direct în S3 (progress).
  3. Confirmare upload.
  4. Backend pornește MediaConvert + Rekognition.
  5. Clipul apare ca „În procesare” pe profil.
- **Stări:** uploading (procent, pauză/anulare), processing, published, rejected_auto (motiv generic + detalii în notificări), error (retry fără re-editare dacă S3 a reușit).
- **Offline:** draft local; publicarea așteaptă rețea.

### SCR-UPLOAD-PROGRESS — Progres global

- Banner sau ecran mic cu job-urile active; tap → detaliu.

### SCR-DRAFTS — Drafturi

- **Locație:** Profil → tab Drafturi și Creează → Drafturi.
- **Acțiuni:** deschide, șterge, publică.
- **Empty:** „Nu ai drafturi”.
- **Stocare:** local + sync cloud opțional (**[DESCHIS]** Q-PROD-06).

---

## 6. Profil

### SCR-PROFILE-SELF — Profil propriu

- **Header:** avatar, username, nume, bio, link, contoare (urmăritori, urmăriri, aprecieri), Editează profil, Setări, Portofel, Studio.
- **Tab-uri:** Clipuri, Drafturi, Favorite, Aprecieri (Aprecierile pot fi private — vezi setări).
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

- **Ținte:** clip, comentariu, utilizator, mesaj, LIVE, sunet.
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

- Afișează condițiile: vârstă, vechime cont, follow-eri minimi, fără sancțiuni active, telefon verificat dacă e cerut (**[DESCHIS]** Q-LIVE-01).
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

- Player, titlu, gazdă, follow, spectatori, chat, like-uri (tap-uri inimioare), cadouri, share, raportare, ieșire.
- **Swipe vertical:** următorul LIVE recomandat.
- **Stări:** loading stream, live, host_ended, kicked, geo_blocked, error.

### SCR-LIVE-CHAT — Chat LIVE (overlay + sheet)

- Mesaje, sistem (X a trimis cadou), moderare.
- **Validări:** 1–200 caractere; slow mode; filtru; mute.

### SCR-LIVE-GIFTS — Catalog cadouri

- Grid cadouri cu preț în coins, sold curent, cumpără coins dacă sold insuficient.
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

- Sold coins, sold diamonds (dacă e creator), puncte (scurtătură), istoric recent.
- CTA: Cumpără coins, Retrage diamonds, Vezi puncte.

### SCR-WALLET-BUY — Cumpără coins

- Pachete IAP Google Play, preț localizat, bonus eventual.
- **Flux:** selectează pachet → Google Play Billing → confirmare server → credit ledger.
- **Stări:** pending_store, pending_server, success, cancelled, error, already_processed (idempotent).
- **Offline:** blocat.

### SCR-WALLET-HISTORY — Istoric tranzacții

- Filtre: coins, diamonds, retrageri, cadouri, ajustări.
- Rând: tip, sumă, sold după, dată, status.

### SCR-WALLET-WITHDRAW — Retragere diamonds

- Condiții: KYC aprobat, prag minim, perioadă de hold, metodă de plată.
- Câmpuri: sumă, metodă, confirmare.
- **Stări:** submitted, in_review, paid, rejected.

### SCR-WALLET-KYC — Verificare identitate creator

- Date legale, document, selfie/liveness dacă e cerut de furnizor.
- Explicație GDPR + temei legal.
- **Stări:** not_started, pending, approved, rejected, needs_more_info.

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

- Listă secțiuni: Cont, Securitate, Confidențialitate, Notificări, Preferințe conținut, Portofel & plăți, LIVE, Chamey Studio, Accesibilitate, Limbă, Stocare & cache, Date personale (GDPR), Suport & legal, Deconectare.

### SCR-SETTINGS-ACCOUNT — Cont

- Email, telefon (opțional), username, dată naștere (read-only), tip cont, dezactivare, ștergere.

### SCR-SETTINGS-SECURITY — Securitate

- Schimbă parola, sesiuni, alerte login, 2FA (**[DESCHIS]** Q-TECH-02), dispozitive de încredere.

### SCR-SETTINGS-PRIVACY — Confidențialitate

- Cont privat, cine poate comenta, cine poate scrie, cine vede listele, cine vede aprecierile, descărcări, duet, sugestii, status activitate, blocări.

### SCR-SETTINGS-BLOCKED — Conturi blocate

- Listă, deblochează.
- **Empty:** „Niciun cont blocat”.

### SCR-SETTINGS-NOTIFICATIONS — Notificări

- Master push, categorii, ore liniștite, sunet/vibrație.

### SCR-SETTINGS-CONTENT — Preferințe conținut

- Interese, limbi preferate, mod restricționat, cuvinte filtrate, reset For You.

### SCR-SETTINGS-WALLET — Portofel & plăți

- Istoric, metode retragere, facturi coins, PIN portofel (**[DESCHIS]** Q-MON-04).

### SCR-SETTINGS-LIVE — LIVE

- Default cadouri, cine poate comenta, moderatori salvați, replay, notificări când urmăresc LIVE.

### SCR-SETTINGS-STUDIO — Preferințe Studio

- Email rapoarte, fus orar programări, watermark descărcare.

### SCR-SETTINGS-A11Y — Accesibilitate

- Reduce motion, contrast, subtitrări, text mai mare (respectă setarea sistem), haptic.

### SCR-SETTINGS-LANGUAGE — Limbă

- Limba aplicației: Română, English (listă extensibilă). Implicit: limba sistemului dacă e suportată, altfel română.

### SCR-SETTINGS-STORAGE — Stocare & cache

- Spațiu folosit, șterge cache, calitate redare, prefetch, descărcări offline (dacă există).

### SCR-SETTINGS-DATA — Date personale

- Consimțăminte, export date, ștergere cont, jurnal cereri.

### SCR-SETTINGS-SUPPORT — Suport & legal

- Centru ajutor, contact, raportează problemă, Termeni, Confidențialitate, Ghid comunitate, licențe open source, versiune app.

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

---

## 16. GDPR (ecrane dedicate)

Pe lângă setările de date:

### SCR-GDPR-DOWNLOAD-READY — Export gata

- Deep link din email/notificare; download; expirare 7 zile.

### SCR-GDPR-DELETE-PENDING — Ștergere în curs

- Cont dezactivat, countdown grație, Anulează ștergerea (login + confirmare).

### SCR-GDPR-MINOR — Cont adolescent

- Ecran informativ cu restricții: DM limitat, LIVE restricționat, personalizare, descărcări.

---

## 17. Transfer de urmăritori

### SCR-FT-INTRO — Introducere

- Explică: mutarea se face doar cu acordul fiecărui urmăritor; nu se transferă automat; există termen de expirare.

### SCR-FT-START — Pornește transfer

- **Câmpuri:** username destinație, motiv opțional (max 200).
- **Validări:** destinație existentă, diferită de sursă, ambele conturi ale aceluiași owner dovedit, fără transfer activ pe sursă, sursa are urmăritori, limite anti-abuz.

### SCR-FT-VERIFY-SOURCE — Verificare cont sursă

- Re-autentificare (parolă + cod email). Sesiunea curentă trebuie să fie pe contul sursă.

### SCR-FT-VERIFY-TARGET — Verificare cont destinație

- Login pe destinație pe același dispozitiv sau cod de unică folosință trimis pe emailul destinației + confirmare în sesiunea destinației.
- Ambele dovezi sunt obligatorii înainte de trimiterea notificărilor.

### SCR-FT-REVIEW — Revizuire

- Număr urmăritori eligibili, excluși (blocați, conturi șterse, minori cu restricții), dată expirare (implicit 14 zile, **[DESCHIS]** Q-FT-02), text notificare.
- Confirmare finală.

### SCR-FT-STATUS — Status transfer (sursă și destinație)

- Contoare: notificați, acceptați, refuzați, expirați, anulați.
- Listă urmăritori cu status (vizibilă owner-ului; fără date în plus față de lista de urmăritori).
- Acțiuni: Anulează transferul (oprește invitațiile pending; follow-urile deja acceptate rămân la destinație, cu excepția ferestrei de undo **[DESCHIS]** Q-FT-03).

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
  Welcome --> Consent[SCR-CONSENT]
  Welcome --> Age[SCR-AGE-GATE]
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
| Upload | progress | fără drafturi / galerie goală | upload/procesare | draft local, publicare amânată |
| Profil | skeleton | fără clipuri | retry | cache profil |
| Interacțiuni | sheet comments | fără comentarii | retry / rate limit | like local optimist cu reconciliere |
| Mesaje | inbox skeleton | inbox/cereri goale | retry | cache thread, send pending |
| Notificări | listă | fără notificări | retry | cache |
| LIVE | connecting | fără LIVE-uri | ingest/playback | imposibil de pornit; viewer error |
| Studio | carduri | creator nou | retry | cache analytics |
| Portofel | sold | fără tranzacții | IAP/server | sold cache, cumpărare blocată |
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
