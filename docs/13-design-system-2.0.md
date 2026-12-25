# 13 — Chamey Design System 2.0 (Etapa 4)

Fundația vizuală pentru Chamey 2.0. Acest document acoperă **doar Etapa 4**: audit, identitate nouă, token-uri, componente, motion și catalog intern. Ecranele existente din Etapele 1–3 **nu** sunt redesenate aici. Fluxurile de business, contractele API, `backend/` și `infra/` rămân neschimbate.

Nume intern al identității: **Chamey Nocturne**.

---

## 1. Audit UI existent (Living Ink, 0.3.3)

Fișiere analizate sub `android/app/src/main/java/app/chamey/android/ui/`.

### 1.1 Inventar

| Zonă | Fișiere | Observație |
| --- | --- | --- |
| Temă | `theme/ChameyTheme.kt` | Paletă Living Ink verde-violet; dark `#0B1411`, nu OLED |
| Primitive | `ChameyButton`, `ChameyTextField`, `ChameyLayout`, `ChameyStates`, `ChameyLogo` | Mix de componente custom și Material 3 brut |
| Auth | Welcome, Login, Signup, Verify, Forgot, Reset, AuthScaffold, Gate, Legal, Splash | Funcționale; aspect de formular Material |
| Shell | `MainShell`, `ProfileHomeScreen`, `SettingsScreen` | Tab bar cu Material Icons Rounded |
| Media | `CreateScreens`, `PlayerSoundScreens` | Slider/Switch Material; player fără chrome DS |
| Legacy | `HomeScreen.kt` | Ecran Stage 2 nefolosit de navigație |

### 1.2 Inconsistențe concrete

1. **Dark mode nu este OLED.** Canvas-ul este `#0B1411` (verde-cerneală). Pe panouri OLED pixelii rămân aprinși; contrastul de noapte și economia de energie sunt sub nivelul cerut pentru un produs video premium.
2. **Paleta Living Ink este o identitate de etapă, nu un sistem scalabil.** Verde `#3DDC97` + violet `#6C63E0` apar pe logo, CTA Create și accente, cu gradient folosit ca semnătură. Directiva cere o identitate nouă, nu păstrarea automată a acestei palete.
3. **Componente Material 3 nepersonalizate.** `Button`, `OutlinedButton`, `TextButton`, `OutlinedTextField`, `CircularProgressIndicator`, `Slider`, `Switch`, `AlertDialog`, `Checkbox` aduc ripple dreptunghiular, label floating și densitate generică.
4. **Butoane fără stări complete.** `ChameyButton` nu expune disabled, loading, pressed sau focused. Înălțimea 52 dp și textul `small` (13 sp) slăbesc ierarhia CTA.
5. **Input-uri oversized / outlined.** `OutlinedTextField` cu label Material, container umplut și bordură pe toate laturile. Lipsesc helper, counter, multiline dedicat și dimensiune compactă.
6. **Iconografie inconsistentă.** Bottom bar și search folosesc `Icons.Rounded.*` (set Material). Nu există un set semi-filled Chamey. Starea activă schimbă doar tint-ul, nu greutatea vizuală.
7. **Bottom navigation generică.** Create este un cerc cu gradient verde-violet și `Icons.Rounded.Add`. Tab-urile nu au stare semi-filled. Indicatorul de selecție lipsește.
8. **Carduri și containere în exces.** Settings, empty states, metric cards și wallet cards sunt toate `RoundedCornerShape(20.dp)` pe `surface`. Empty state dublează titlul în `ChameyErrorState`.
9. **Spațiere ruptă.** `ChameySpacing.s1` este 8 dp, dar `s8` este 32 dp — scara nu este monotonă. Unele ecrane folosesc `s6` (48 dp) ca padding de ecran, altele `screen` (20 dp) sau `s4` (32 dp în scara actuală).
10. **Tipografie incompletă.** Scala de produs are Title/Subtitle/Body/Small. Alias-urile `h1`/`caption` există, dar nu există stil tabular pentru statistici, nici ierarhie display separată de logo.
11. **Lipsă sistem de motion.** Nu există token-uri de durată/easing, tranziții de sheet, like/follow, schimbare de temă sau respectarea `ANIMATOR_DURATION_SCALE`.
12. **Lipsă skeleton, badge, avatar, toast, dialog, bottom sheet, progress stepped.** Stările loading/empty/error sunt minime și inconsistente între Splash, Profile și Player.
13. **Accesibilitate parțială.** Unele controale icon-only au `contentDescription`; multe `clickable` din Settings/Profile nu garantează 48 dp. Nu există `LocalReducedMotion`.
14. **Temă XML de fereastră** încă folosește `#0B1411`, aliniată la Living Ink, nu la OLED.
15. **`HomeScreen.kt` este mort.** Nu este referit din `ChameyRoot`; rămâne un artefact Stage 2.
16. **Player și Create** amestecă primitive DS cu controale Material și text clickable fără rol de buton.
17. **Light theme** folosește fundal mint `#F4F8F5`, derivat din Living Ink, nu o suprafață neutră de produs.
18. **Focus, pressed și error** nu sunt modelate ca stări de componentă reutilizabile.

Aceste probleme rămân vizibile pe ecranele 1–3 până la etapa de redesign. Etapa 4 livrează sistemul nou alături de UI-ul existent, fără a rupe fluxurile.

---

## 2. Direcție vizuală — Chamey Nocturne

Chamey 2.0 este o platformă video de noapte: pânză OLED, suprafețe de grafit cald, un singur accent de **șofran** (lumina de pe solzii cameleonului) și un contra-accent **lagoon** pentru informație. Identitatea evită cyan+magenta, jade+violet Living Ink, Material purple și neon.

Principii:

1. **Minimalism sofisticat.** Conținutul video este eroul; chrome-ul este subțire.
2. **Ierarhie clară.** Un CTA primar pe ecran; restul sunt tonale sau ghost.
3. **OLED adevărat.** Canvas `#000000`; treptele de suprafață sunt grafit, nu verde.
4. **Light Mode de hârtie caldă.** Nu mint, nu gri rece de template.
5. **Accent controlat.** Șofranul marchează acțiunea; nu umple fundaluri.
6. **Fără gradient de brand pe controale.** Gradientul rămâne, eventual, pentru momente editoriale viitoare — nu pentru butoane.
7. **Iconografie semi-filled.** Fill 28% + stroke 1.75, același grid 24.
8. **Press tactil.** Scale + opacitate, fără highlight dreptunghiular Material.
9. **Motion scurt.** 80–400 ms; reduced motion taie deplasările.
10. **Accesibilitate AA minim**, ținte 48 dp, informația nu stă doar în culoare.

---

## 3. Paletă semantică

### 3.1 De ce aceste culori

| Decizie | Justificare |
| --- | --- |
| Canvas dark `#000000` | OLED real; video-ul stă pe negru, ca într-o sală de cinema |
| Grafit `#0C0C0E` / `#161618` / `#1E1E22` | Trepte de suprafață fără tentă verde; cardurile nu „plutesc” |
| Text `#F5F2EC` | Alb cald, nu `#FFFFFF` clinic; 18.8:1 pe negru |
| Șofran `#F0B45A` | Accent original, cald, fotografic; 11.4:1 pe negru; nu copiază TikTok/IG |
| Șofran închis `#8F5410` pe light | Același brand, contrast AA pe hârtie |
| Lagoon `#5EC8D8` / `#1F7A88` | Informație și social secundar; rece, fără a deveni al doilea CTA |
| Rose `#E85A6B` | Like / live; cald, distinct de roșul generic |
| Porcelain `#F6F3EE` | Light canvas; hârtie, nu mint Living Ink |

### 3.2 Dark OLED

| Token | Hex | Rol |
| --- | --- | --- |
| `canvas` | `#000000` | fundal ecran |
| `canvasImmersive` | `#000000` | feed, cameră, player |
| `surface` | `#0C0C0E` | bare, sheet-uri |
| `surfaceRaised` | `#161618` | meniuri, grupuri |
| `input` | `#141416` | câmpuri |
| `overlay` | `#1E1E22` | dialog |
| `borderSubtle` | `#2C2C32` | separatoare |
| `borderStrong` | `#4A4A52` | focus secundar |
| `textPrimary` | `#F5F2EC` | titluri, body |
| `textSecondary` | `#B8B3AA` | meta |
| `textMuted` | `#8A857C` | placeholder (AA pe canvas) |
| `textInverse` | `#1A1208` | text pe șofran |
| `textOnVideo` | `#FFFFFF` | overlay |
| `actionPrimary` | `#F0B45A` | CTA |
| `actionPrimaryPressed` | `#D4923A` | pressed |
| `actionSecondary` | `#5EC8D8` | lagoon |
| `actionDanger` | `#E85A6B` | distructiv / like |
| `success` | `#3DDC97` → `#3CB87A` | succes |
| `warning` | `#E0B04A` | avertisment |
| `focusRing` | `#F0B45A` | focus |
| `scrim` | `#000000CC` | modal |

### 3.3 Light

| Token | Hex | Rol |
| --- | --- | --- |
| `canvas` | `#F6F3EE` | fundal |
| `canvasImmersive` | `#000000` | video rămâne imersiv |
| `surface` | `#FFFCF8` | suprafață |
| `surfaceRaised` | `#EFEAE3` | raised / input |
| `input` | `#EFEAE3` | câmpuri |
| `overlay` | `#FFFCF8` | dialog |
| `borderSubtle` | `#D9D1C6` | separatoare |
| `borderStrong` | `#B7AFA4` | focus secundar |
| `textPrimary` | `#161412` | text |
| `textSecondary` | `#5C564E` | meta |
| `textMuted` | `#6B645C` | placeholder AA |
| `textInverse` | `#FFFCF8` | text pe CTA |
| `actionPrimary` | `#8F5410` | CTA |
| `actionPrimaryPressed` | `#6F400C` | pressed |
| `actionSecondary` | `#1F7A88` | lagoon |
| `actionDanger` | `#C73A52` | distructiv |
| `success` | `#1F7A54` | succes |
| `warning` | `#8A5A08` | avertisment |
| `focusRing` | `#8F5410` | focus |

System Theme urmează `isSystemInDarkTheme()` și rezolvă Dark OLED sau Light.

---

## 4. Tipografie

- **UI:** Plus Jakarta Sans (Regular / Medium / SemiBold / Bold) — deja licențiat OFL în repo.
- **Brand / display:** Fraunces SemiBold — wordmark și momente editoriale.
- **Statistici:** Plus Jakarta Sans cu `FontFeature.tabularFigures`.

| Token | Size / Line | Weight | Folosire |
| --- | --- | --- | --- |
| `display` | 34 / 40 | SemiBold Fraunces | catalog, splash viitor |
| `title` | 28 / 34 | SemiBold | titlu ecran |
| `h1` | 24 / 30 | SemiBold | secțiune |
| `h2` | 20 / 26 | SemiBold | subsecțiune |
| `body` | 16 / 24 | Regular | text principal |
| `bodyStrong` | 16 / 24 | SemiBold | emphasis |
| `callout` | 14 / 20 | Medium | butoane, tab-uri |
| `caption` | 12 / 16 | Medium | meta |
| `micro` | 11 / 14 | SemiBold | badge |
| `stat` | 28 / 32 | SemiBold tabular | Studio |

---

## 5. Spațiere, formă, elevație, opacitate

Spațiere (dp): 0, 2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64. Padding ecran: 20.

Radius: xs 8, sm 12, md 16, lg 20, xl 28, full 999. Input 12. Button 14. Sheet 28.

Border: hairline 1, focus 2.

Elevație: tonală, nu umbre grele. Dark = treaptă de grafit. Light = umbră 0–8% ink.

Opacitate: disabled 0.38, pressed 0.86, scrim 0.80, skeleton 0.12, icon fill 0.28.

---

## 6. Pachet `app.chamey.android.designsystem`

Independent de ViewModel, repository și API.

| Subpachet | Conținut |
| --- | --- |
| `tokens` | culori, tipografie, spațiu, formă, opacitate |
| `theme` | `ChameyThemeMode`, `ChameyDsTheme`, contrast WCAG |
| `icons` | `ChameyIcons` semi-filled |
| `motion` | `ChameyMotion`, `ChameyHaptics` |
| `components` | controale reutilizabile |
| `accessibility` | 48 dp, heading, reduced motion |
| `catalog` | `DesignSystemCatalogScreen` |

Tema Living Ink din `ui.theme` rămâne activă pe ecranele 1–3 până la redesign.

---

## 7. Motion

| Token | Durată | Folosire |
| --- | --- | --- |
| instant | 80 ms | press |
| fast | 160 ms | chip, toggle |
| base | 240 ms | sheet, dialog, temă |
| slow | 400 ms | like, follow |
| screen | 280 ms | navigare |

Easing: standard `(0.2, 0, 0, 1)`, emphasized `(0.2, 0, 0, 1)`, decelerate `(0, 0, 0, 1)`.

`LocalChameyReducedMotion` citește `Settings.Global.ANIMATOR_DURATION_SCALE == 0`, cu override din catalog. Duratele > 160 ms devin fade 80 ms; shimmer, pulse și burst se opresc.

Haptic: tick la toggle, confirm la like/follow, reject la eroare — prin `LocalHapticFeedback`.

---

## 8. Catalog intern

`DesignSystemCatalogScreen` este disponibil **doar** în `BuildConfig.DEBUG`, dintr-un buton discret în Setări. Release nu îl afișează și nu schimbă fluxurile.

Catalogul expune: paletă, tipografie, iconițe, motion, toate componentele în stările normal / pressed / focused / disabled / loading / error, switch Dark OLED / Light / System și toggle reduced motion.

---

## 9. Ce nu face Etapa 4

- Nu redesenează Welcome, Auth, Profile, Create, Player, Settings.
- Nu înlocuiește `ui.theme.ChameyTheme` pe fluxurile existente.
- Nu implementează Feed, Follow, Comments, Follower Transfer, Studio backend.
- Nu atinge `backend/` sau `infra/`.
- Nu prezintă statistici simulate ca date reale; componentele Studio sunt UI pur, cu props tipizate.

Etapa următoare de UI poate adopta aceste primitive ecran cu ecran, după aprobare.
