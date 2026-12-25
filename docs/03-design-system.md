# 03 — Design System Chamey

**Obligatoriu pentru toate etapele următoare.** Ecranele noi trebuie să folosească token-urile, componentele și primitivele din acest document și din `android/app/src/main/java/app/chamey/android/ui/`.

## 0. Contract vizual curent (0.3.2)

- Dark implicit: fundal `#0B1411`, suprafață `#14211C`, input `#1A2A23`, verde `#3DDC97`, violet `#6C63E0`, text `#F4FBF7` / `#A8BDB3`, eroare `#FF6B6B`.
- Light: fundal mint `#F4F8F5`, carduri albe, text pin `#10211B`, accente accesibile.
- Gradient verde→violet **doar** pe logo, CTA Creează și momente speciale.
- Plus Jakarta Sans static (Regular/Medium/SemiBold/Bold). Serif Fraunces doar pentru `ChameyLogo`.
- Scară: Title 28, Subtitle 20, Body 16, Small 13.
- Grid 8 dp, margini ecran 20 dp, butoane 52 dp / radius 16, input radius 14, card radius 20.
- Primitive obligatorii: `ChameyBottomBar`, `ChameyVideoOverlayLayout`, `ChameySettingsCardGroup`, `ChameySearchField`, `ChameyStudioMetricCard`, `ChameyWalletBalanceCard`, `ChameyLoadingState`, `ChameyEmptyState`, `ChameyErrorState`, `ChameyOfflineBanner`.
- Tema Dark / Light / System se persistă local.

Identitate vizuală originală pentru Chamey. Pattern-urile de interacțiune ale video-ului scurt (feed vertical, overlay, gesturi) sunt familiare; paleta, tipografia, formele, iconografia și motion-ul sunt ale Chamey.

Metaforă de brand: **cameleonul** — adaptare, lumină pe suprafețe închise, accente care își schimbă temperatura (jad → ambră → iris), fără a copia estetica alb-negru cu cyan/magenta a altor aplicații de gen.

Nume vizual intern: **Chamey Living Ink**.

---

## 1. Principii

1. **Suprafață calmă, conținut viu.** Fundalurile sunt liniștite; culoarea accent apare pe acțiuni, progres și momente de recompensă.
2. **Lizibilitate pe video.** Overlay-urile au scrim și contrast garantat; textul pe clip nu se bazează pe culoarea cadrului.
3. **Un singur accent dominant pe ecran.** Jadul este acțiunea primară; ambra este recompensă/portofel; irisul este LIVE și social special.
4. **Forme organice, nu pastile generice peste tot.** Radius mediu, colțuri moi, avataruri circulare, carduri cu 16–20 dp.
5. **Motion cu sens.** Animațiile explică ierarhia (sheet, like, gift). Reduce motion le scurtează sau le elimină.
6. **Accesibilitate din start.** Contrast AA minim, ținte 48 dp, TalkBack pe toate controalele icon-only.

---

## 2. Paletă

### 2.1 Primitive

| Token | Hex | Rol |
| --- | --- | --- |
| `ink.950` | `#07110E` | fundal dark cel mai adânc |
| `ink.900` | `#0C1814` | fundal dark principal |
| `ink.800` | `#13241E` | suprafață dark ridicată |
| `ink.700` | `#1C332B` | suprafață dark 2 |
| `ink.600` | `#2A4A3E` | borduri dark |
| `mist.50` | `#F3F7F4` | fundal light principal |
| `mist.100` | `#E7EEE9` | suprafață light 2 |
| `mist.200` | `#D5E0D9` | borduri light |
| `jade.400` | `#3DDC97` | jad luminos, dark theme primary |
| `jade.500` | `#1FA97A` | jad principal |
| `jade.600` | `#178560` | jad pressed / light theme primary |
| `jade.700` | `#116348` | jad text pe light |
| `amber.400` | `#F0B429` | ambră luminos |
| `amber.500` | `#E09B12` | recompense, coins |
| `amber.700` | `#9A6808` | ambră text pe light |
| `iris.400` | `#8B7CFF` | iris luminos, LIVE |
| `iris.500` | `#6B5CE7` | LIVE, social special |
| `iris.700` | `#4638B0` | iris text pe light |
| `coral.500` | `#E25B4C` | pericol, live recording, ștergere |
| `coral.600` | `#C4473A` | pericol pressed |
| `success.500` | `#2FBF71` | succes |
| `warning.500` | `#E0A100` | avertisment |
| `info.500` | `#3A8DDE` | informativ |
| `white` | `#FFFFFF` | text pe scrim, iconițe pe video |
| `black` | `#000000` | scrim |

### 2.2 Semantic — Dark (implicit la lansare, **[DESCHIS]** Q-PROD-07)

| Token | Valoare | Folosire |
| --- | --- | --- |
| `color.bg.canvas` | `ink.900` | fundal ecran |
| `color.bg.canvasImmersive` | `ink.950` | feed, cameră, LIVE |
| `color.bg.surface` | `ink.800` | carduri, sheet-uri |
| `color.bg.surfaceRaised` | `ink.700` | meniuri, inputuri |
| `color.bg.overlay` | `#07110ECC` | scrim 80% |
| `color.border.subtle` | `ink.600` | separatoare |
| `color.border.strong` | `#3D6B5A` | focus, input activ |
| `color.text.primary` | `#F4FBF7` | titluri, body |
| `color.text.secondary` | `#B7C9C0` | meta, hint |
| `color.text.muted` | `#7E948A` | placeholder, disabled |
| `color.text.inverse` | `ink.950` | text pe buton jad |
| `color.text.onVideo` | `#FFFFFF` | overlay feed |
| `color.action.primary` | `jade.400` | CTA |
| `color.action.primaryPressed` | `jade.500` | pressed |
| `color.action.reward` | `amber.400` | coins, puncte |
| `color.action.live` | `iris.400` | LIVE |
| `color.action.danger` | `coral.500` | distructiv |
| `color.focus.ring` | `jade.400` | focus TalkBack/keyboard |
| `color.like` | `#FF6B7A` | inimă like — coral cald, nu roșu TikTok identic; se poate ajusta |
| `color.online` | `jade.400` | presence |

### 2.3 Semantic — Light

| Token | Valoare | Folosire |
| --- | --- | --- |
| `color.bg.canvas` | `mist.50` | fundal |
| `color.bg.canvasImmersive` | `ink.950` | feed-ul rămâne imersiv închis |
| `color.bg.surface` | `#FFFFFF` | carduri |
| `color.bg.surfaceRaised` | `mist.100` | inputuri |
| `color.border.subtle` | `mist.200` | separatoare |
| `color.text.primary` | `#10211B` | text |
| `color.text.secondary` | `#4A6358` | meta |
| `color.text.muted` | `#7A9186` | placeholder |
| `color.action.primary` | `jade.600` | CTA |
| `color.action.reward` | `amber.700` | text/icon recompensă pe light |
| `color.action.live` | `iris.700` | LIVE pe light |
| `color.action.danger` | `coral.600` | distructiv |

### 2.4 High contrast

- Text primary pe dark: `#FFFFFF`
- Borduri: `#8FB8A6`
- Primary: `#7DFFC2`
- Focus ring 2 dp + offset

### 2.5 Gradienturi de brand

- `gradient.brand`: `jade.500` → `iris.500` (135°) — splash, badge creator, progress brand
- `gradient.reward`: `amber.400` → `jade.400` — coins, level up
- `gradient.live`: `iris.500` → `coral.500` — inel LIVE pe avatar
- `gradient.scrimBottom`: transparent → `#07110EE6` — overlay feed

Gradienturile nu se folosesc ca fundal de text lung.

---

## 3. Tipografie

Familii propuse (licență OFL, de confirmat la implementare):

- **Display / brand:** `Fraunces` sau `Newsreader` — doar logo wordmark și titluri de campanie. Dacă se dorește un sans pur, wordmark-ul rămâne custom lettering.
- **UI:** `Plus Jakarta Sans` — toate ecranele de produs.
- **Numeric tabular:** `Plus Jakarta Sans` cu `tnum` pentru contoare, solduri, timere LIVE.

Fallback Android: `sans-serif`.

| Token | Size / Line | Weight | Folosire |
| --- | --- | --- | --- |
| `type.display` | 32 / 40 | 650 | splash, empty hero |
| `type.h1` | 24 / 32 | 650 | titlu ecran |
| `type.h2` | 20 / 28 | 600 | secțiuni |
| `type.h3` | 17 / 24 | 600 | card title |
| `type.body` | 16 / 24 | 400 | text principal |
| `type.bodyStrong` | 16 / 24 | 600 | emphasis |
| `type.callout` | 14 / 20 | 500 | butoane, tab-uri |
| `type.caption` | 12 / 16 | 500 | meta, timestamp |
| `type.micro` | 11 / 14 | 600 | badge, counter mic |
| `type.overlay` | 15 / 20 | 500 | descriere pe feed, cu shadow |

Reguli:

- Maximum 2 greutăți pe un ecran dens.
- Contoarele folosesc tabular numbers.
- Textul pe video are shadow `0 1 2 #00000099`.
- Dynamic type: respectă scala sistem + `a11y.largerText`.

Wordmark: „Chamey” cu litera **C** care sugerează o spirală scurtă (coada cameleonului), fără mascotă obligatorie în UI-ul dens. Mascota poate apărea în empty states și onboarding.

---

## 4. Spațiere, grid, radius, elevație

### 4.1 Spațiere (dp)

| Token | Valoare |
| --- | --- |
| `space.0` | 0 |
| `space.1` | 4 |
| `space.2` | 8 |
| `space.3` | 12 |
| `space.4` | 16 |
| `space.5` | 20 |
| `space.6` | 24 |
| `space.8` | 32 |
| `space.10` | 40 |
| `space.12` | 48 |
| `space.16` | 64 |

Padding ecran standard: `space.4`. Feed-ul este edge-to-edge.

### 4.2 Grid

- Telefon: 4 coloane, gutter 16, margin 16.
- Grid profil: 3 coloane, gap 2 (thumbnail-uri).
- Tabletă: conținut max 720 dp centrat, feed tot full-bleed.

### 4.3 Radius

| Token | Valoare | Folosire |
| --- | --- | --- |
| `radius.xs` | 6 | chip mic |
| `radius.sm` | 10 | input, buton mic |
| `radius.md` | 14 | buton, card compact |
| `radius.lg` | 20 | sheet, dialog |
| `radius.xl` | 28 | bottom sheet mare |
| `radius.full` | 999 | avatar, pill tab, FAB |

### 4.4 Elevație

Chamey folosește elevație discretă + bordură, nu umbre grele.

| Token | Dark | Light |
| --- | --- | --- |
| `elev.0` | fără umbră | fără umbră |
| `elev.1` | bordură `border.subtle` | umbră 0 1 2 `#10211B14` |
| `elev.2` | suprafață `surfaceRaised` | umbră 0 4 12 `#10211B1F` |
| `elev.3` | sheet | umbră 0 12 32 `#10211B29` |

### 4.5 Icon size și hit target

- Icon inline: 20
- Icon bară: 24
- Icon overlay feed: 28–32
- Hit target minim: 48×48
- Avatar feed: 44
- Avatar profil: 88

---

## 5. Temă Jetpack Compose

Implementarea viitoare mapează token-urile la `MaterialTheme` + `ChameyTheme` extended colors.

Structură recomandată (doar specificație, fără cod în Etapa 0):

- `ChameyTheme(darkTheme, highContrast, reduceMotion)`
- `ChameyColors` — semantic colors
- `ChameyTypography` — type scale
- `ChameySpacing` / `ChameyRadius` / `ChameyElevation`
- `LocalChameyColors`, `LocalReduceMotion`

Feed-ul, camera și LIVE forțează paleta imersivă închisă chiar dacă aplicația e pe light theme.

---

## 6. Componente Compose

Fiecare componentă listează variante, stări și note de accesibilitate.

### 6.1 Acțiuni

**`ChameyButton`**

- Variante: `primary`, `secondary`, `ghost`, `danger`, `reward`, `live`
- Mărimi: `sm` 36h (doar în liste dense, hit 48), `md` 48h, `lg` 56h
- Stări: default, pressed, disabled, loading
- Loading: label rămâne, spinner înlocuiește iconița
- TalkBack: rol Button, state disabled/busy

**`ChameyIconButton`**

- 48 hit, icon 24
- Variante: standard, overlay (pe video, fundal `#07110E66`)
- Obligatoriu `contentDescription`

**`ChameyFabCreate`**

- Butonul central din bottom bar, formă squircle `radius.lg`, gradient brand
- Nu este un cerc generic cu plus; plus-ul e în interior, 24 dp

### 6.2 Input

**`ChameyTextField`**

- Label deasupra, helper/error dedesubt
- Stări: idle, focused, filled, error, disabled
- Counter pentru bio, descriere, comentariu

**`ChameySearchField`**

- Pill `radius.full`, icon search, clear

**`ChameyOtpField`**

- 6 celule, paste support, auto-submit

**`ChameyChip`**

- Filter, choice, hashtag
- Selected: fill jade 16% + bordură jade

**`ChameySwitch` / `ChameyCheckbox` / `ChameyRadio`**

- Track jade când on
- Checkbox pentru Termeni, niciodată pre-bifat

### 6.3 Navigare

**`ChameyBottomBar`**

- 5 destinații; Create e ridicat 8 dp
- Indicator activ: punct jad sub icon, nu underline TikTok
- Badge unread pe Mesaje

**`ChameyTopBar`**

- Titlu `h2`, back, acțiuni
- Feed: tab-uri For You / Following centrate, text `callout`, activ = primary + indicator 16×3 dp

**`ChameyTabs`**

- Profil: Clipuri, Drafturi, Favorite, Aprecieri
- Scrollabile dacă nu încap

### 6.4 Conținut

**`ChameyAvatar`**

- Size: 24, 32, 44, 64, 88
- Inel LIVE: gradient live, 2.5 dp
- Inel story/nefolosit: nu introducem stories în v1

**`ChameyVideoOverlay`**

- Coloană dreapta: avatar+follow, like, comment, bookmark, share, gift
- Stânga jos: username, descriere, sunet marquee
- Scrim bottom obligatoriu

**`ChameySoundBadge`**

- Pill pe overlay: icon notă + titlu marquee + autor
- Tap titlu → pagina sunetului; tap autor → profil
- Stări: available, reuse_off, blocked, muted

**`ChameySoundPageHeader`**

- Waveform static, titlu `h1`, autor, contor clipuri
- CTA primary „Folosește sunetul”; secondary favorite; preview play

**`ChameyWaveformTrimmer`**

- Waveform 64 dp height, handle start/end 48 dp hit
- Selecție jade 24% ; timp tabular
- Reduce motion: fără animație de playhead rapidă, doar poziție

**`ChameyVolumeMixer`**

- Două slidere etichetate: „Sunet clip” și „Sunet ales”
- Valoare 0–100, haptic la capete dacă `a11y.haptic`

**`ChameySoundRow`**

- Folosit în picker și favorite: titlu, autor, durată, play, heart

**`ChameyPinPad`**

- 6 celule, nu afișează cifrele; eroare + lock countdown

**`ChameyVideoGridItem`**

- 9:16, views, badge status (processing, rejected, scheduled, private)

**`ChameyUserRow`**

- Avatar, nume, username, buton follow

**`ChameyCommentRow`**

- Avatar, username, text, like, reply, timp

**`ChameyNotificationRow`**

- Avatar, text, thumbnail opțional, unread dot jade

**`ChameyWalletBalance`**

- Card cu coins (amber) și diamonds (iris), tabular nums
- Toggle hide balances
- Stări gate: sub 18, țară fără payout, KYC necesar, hold AML/sancțiuni

**`ChameyGiftTile`**

- Icon cadou, nume, preț coins

**`ChameyStatCard`**

- Studio: label, valoare, delta pozitiv/negativ

### 6.5 Feedback

**`ChameySnackbar`**

- Bottom, deasupra barei, 4 s, acțiune opțională (Undo)

**`ChameyBanner`**

- Offline, email neverificat, sancțiune, mentenanță

**`ChameyDialog`**

- Confirmări distructive; butonul danger în dreapta pe LTR

**`ChameyBottomSheet`**

- Handle 32×4, radius xl, max 90% height
- Comentarii, share, gifts, report

**`ChameyEmptyState`**

- Ilustrație cameleon simplificată, titlu, body, CTA

**`ChameySkeleton`**

- Shimmer lent 1.2 s; oprit dacă reduce motion (bloc static `surfaceRaised`)

**`ChameyProgress`**

- Linear pentru upload; circular pentru splash/submit
- Upload lung: progres total + stare „parte N”; procesare fundal: bară indeterminată + text localizat

**`ChameyUploadBanner`**

- Persistent cât timp există upload multipart sau job MediaConvert/Rekognition
- Acțiuni: pauză, reia, anulează
- Nu blochează navigarea în feed

**`ChameyToastLive`**

- „X a trimis Y” în chat LIVE

### 6.6 Media

**`ChameyPlayer`**

- Surface full, tap pause, double-tap like (inimă mare 72 dp, 400 ms)
- Buffering: spinner mic, nu overlay opac
- Captions jos, deasupra descrierii

**`ChameyCoverPicker`**

- Timeline cadre + crop

**`ChameyRecordButton`**

- Inel exterior, interior coral când recording, progress durată pe inel

---

## 7. Iconografie

Stil: outline 1.75 dp, colțuri rotunde, 24 dp grid, fill doar pentru starea activă (like, bookmark, home).

Set minim:

- Navigare: home, discover, create, inbox, profile
- Feed: heart, comment, bookmark, share, gift, more, music, follow plus
- Cameră: flip, flash, timer, speed, beauty, grid
- LIVE: live, viewers, gift, mod, mic, end
- Sunet: note, waveform, favorite heart, scissors trim, speaker mix
- Studio: chart, calendar, wallet
- Setări: lock, bell, eye, globe, accessibility, storage
- Sistem: check, close, warning, offline, search

Iconițele custom se desenează pe același grid. Nu se folosesc pachete care copiază setul vizual al altei aplicații sociale.

App icon: fundal `ink.900`, semn „C” spiralat în gradient jade → iris, fără text mic.

---

## 8. Motion

| Token | Durată | Easing | Folosire |
| --- | --- | --- | --- |
| `motion.instant` | 80 ms | linear | pressed opacity |
| `motion.fast` | 160 ms | standard | chip, toggle |
| `motion.base` | 240 ms | emphasized | sheet, dialog |
| `motion.slow` | 400 ms | emphasized | like burst, gift |
| `motion.feedSnap` | 280 ms | decelerate | snap între clipuri |

Easing:

- standard: cubic-bezier(0.2, 0, 0, 1)
- emphasized: cubic-bezier(0.2, 0, 0, 1) cu durată mai mare
- decelerate: cubic-bezier(0, 0, 0, 1)

Principii:

1. Feed snap urmează degetul; nu se animează peste gest.
2. Like: scale 0.8 → 1.15 → 1.0 pe icon; burst pe double-tap.
3. Gift: traiectorie scurtă spre centru, max 600 ms, skippable.
4. LIVE pulse: inel avatar 1.6 s loop; oprit la reduce motion (inel static).
5. Sheet: slide + fade scrim.
6. Nu se folosesc parallax agresiv sau shake pentru erori; eroarea e text + bordură.

Reduce motion:

- duratele > 160 ms devin 80 ms fade
- shimmer, pulse, gift trajectory, like burst se opresc
- snap feed rămâne, fără overshoot

---

## 9. Layout feed (specificație vizuală)

- Video 9:16 pentru clipurile verticale; clipurile importate landscape se redau letterboxed pe `ink.950`, fără crop distructiv
- Player ABR: HLS preferat pe Android, DASH acceptat; calitate auto / data saver / high
- Clipurile până la 1 oră au scrubber; clipurile scurte păstrează bara de 2 dp
- Safe area: overlay-urile respectă status bar și gesture bar
- Coloana de acțiuni: 12 dp de marginea dreaptă, gap 16
- Descriere: max 2 rânduri collapsed, expand la tap
- Progres clip: bară 2 dp jos, `jade.400` 80% opacity
- Tab-urile For You / Following: top, sub status bar, text onVideo

---

## 10. Ton de voce UI

- Scurt, cald, direct.
- Fără jargon AWS în UI.
- Erori: ce s-a întâmplat + ce poate face omul.
- Exemple:
  - „Nu am putut încărca feed-ul. Reîncearcă.”
  - „Clipul tău se procesează. Te anunțăm când e gata.”
  - „Urmăritorii tăi vor primi o invitație. Nimic nu se mută fără acordul lor.”

Limbi UI la lansare: **English + Română**. Fallback: English. Catalogul de string-uri este extensibil; layout-ul trebuie să suporte texte cu ~30% mai lungi decât EN. Notificările, emailurile și documentele legale folosesc același locale.

---

## 11. Accesibilitate

- Contrast text primary/canvas ≥ 4.5:1; large text ≥ 3:1.
- Overlay pe video: scrim astfel încât textul alb să rămână AA pe cadre deschise.
- Toate icon-only au `contentDescription` localizat (EN/RO la lansare, alte limbi din catalog).
- Ordinea TalkBack pe feed: video (stare play), username, descriere, like, comentarii, bookmark, share, sunet.
- Nu se transmite informație doar prin culoare (LIVE are și label „LIVE”).
- Hit target 48 dp.
- Subtitrări: fundal `#07110ECC`, text alb, stiluri din setări.

---

## 12. Ce evităm deliberat

- Paleta semnătură cyan + magenta pe negru.
- Logo sau wordmark care imită alte branduri de video scurt.
- Copierea exactă a layout-ului de iconițe/animații ale altei aplicații.
- Mascote sau ilustrații stock fără legătură cu Chamey.
- Gradienturi neon pe fiecare card.

---

## 13. Livrabile de design pentru etapele următoare

Etapa 0 fixează token-urile și componentele. Înainte de polish UI în implementare sunt necesare:

- wordmark SVG final
- app icon adaptive (foreground/background)
- set iconițe SVG
- 6 ilustrații empty state
- cataloage i18n EN + RO pentru toate `SCR-*`
- ilustrații gate: vârstă, țară blocked, payout indisponibil
- sunet scurt de gift (opțional)
- motion spec în prototip (opțional)

Aceste asset-uri nu fac parte din Etapa 0.
