# 02 — Inventarul complet al setărilor

Toate setările Chamey, organizate pe secțiunile din `SCR-SETTINGS-HOME`. Pentru fiecare setare: identificator, tip control, valori, implicit, persistenta, impact client și impact backend.

## Convenții

| Coloană | Semnificație |
| --- | --- |
| ID | Cheie stabilă, folosită în API `PATCH /v1/me/settings` și în storage local |
| Control | Toggle, single-select, multi-select, slider, text, acțiune, navigare |
| Persistenta | `local` = doar dispozitiv; `server` = profil utilizator; `both` = server + cache local |
| Impact client | Ce se schimbă imediat în UI/player/notificări locale |
| Impact backend | Ce verifică sau stochează serverul |

Setările `server` se sincronizează la login și la fiecare modificare. Conflict: last-write-wins pe `updatedAt`, cu excepția consimțămintelor GDPR, care sunt append-only în jurnal.

Valorile implicite sunt propunerea de lansare.

---

## 1. Cont

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `account.email` | Email | navigare + formular | email valid | cel de la signup | server | afișează email mascat | Cognito + `users.email`; verificare noul email; notificare pe vechiul |
| `account.phone` | Telefon | navigare + formular | E.164 sau gol | gol | server | afișare mascată | verificare obligatorie pentru LIVE host |
| `account.username` | Username | text | reguli username | cel ales | server | actualizează handle peste tot | unicitate; cooldown 14 zile; redirect vechi 30 zile |
| `account.displayName` | Nume afișat | text | 1–50 | prenume + nume | server | profil, comentarii | `profiles.display_name` |
| `account.language` | vezi secțiunea Limbă | — | — | — | — | — | — |
| `account.policyCountry` | Țara de politică | single-select ISO | țări din matrice | cea de la signup | server | reîncarcă legal, vârstă, portofel | `users.policy_country`; regula cea mai restrictivă |
| `account.declaredCountry` | Țara declarată | single-select ISO | listă țări | din onboarding | server | afișare | `users.declared_country` |
| `account.deactivate` | Dezactivează contul | acțiune + confirmare | — | — | server | logout; profil ascuns | `users.status = deactivated`; conținut ascuns; reversibil la login |
| `account.delete` | Șterge contul | acțiune + re-auth + tastare | — | — | server | ecran pending | job GDPR ștergere/anonimizare |
| `account.type` | Tip cont | read-only / acțiune upgrade | personal, creator, business **[DESCHIS]** | personal | server | badge Studio | eligibility flags |

---

## 2. Securitate

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `security.changePassword` | Schimbă parola | acțiune | politică parolă | — | server | formular | Cognito; opțional revoke alte sesiuni |
| `security.revokeOtherSessionsOnPasswordChange` | Deconectează alte dispozitive la schimbarea parolei | toggle | on/off | on | server | — | revoke refresh tokens |
| `security.sessions` | Sesiuni și dispozitive | navigare | listă | — | server | listă | `user_sessions` |
| `security.loginAlerts` | Alerte la autentificare nouă | toggle | on/off | on | server | push/email | eveniment `auth.new_device` |
| `security.trustedDevices` | Dispozitive de încredere | listă + revocare | — | dispozitivul curent după 2FA/email | server | mai puține challenge-uri | `trusted_devices` |
| `security.twoFactor` | MFA pe cont | toggle + setup | off, TOTP | off | server | challenge la login dacă e on | Cognito MFA; **obligatoriu înainte de retragere** chiar dacă login-ul rămâne fără MFA |
| `security.biometricUnlock` | Deblocare biometrică aplicație | toggle | on/off | off | local | cere biometric la resume după timeout | niciunul |
| `security.appLockTimeout` | Blocare după inactivitate | single-select | imediat, 1 min, 5 min, 15 min, niciodată | 5 min | local | lock screen | niciunul |
| `security.downloadLoginHistory` | Descarcă istoricul de autentificări | acțiune | — | — | server | fișier | export din `auth_events` (GDPR) |

---

## 3. Confidențialitate

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `privacy.privateAccount` | Cont privat | toggle | on/off | off | server | badge privat; follow devine cerere | follow requests; feed Following doar pentru followeri aprobați |
| `privacy.suggestAccount` | Sugerează contul meu altora | toggle | on/off | on | server | — | exclus din candidate generation dacă off |
| `privacy.showActivityStatus` | Arată când sunt activ | toggle | on/off | on | server | presence în DM | presence Redis; respectat la citire |
| `privacy.showFollowLists` | Cine vede listele de follow | single-select | everyone, followers, only_me | everyone | server | ascunde liste | 403 pe endpoint liste |
| `privacy.showLikedVideos` | Cine vede clipurile apreciate | single-select | everyone, only_me | only_me | server | tab Aprecieri | 403 pentru alții dacă only_me |
| `privacy.whoCanComment` | Cine poate comenta | single-select | everyone, followers, friends, nobody | everyone | server | composer disabled | verificare la POST comment |
| `privacy.whoCanDm` | Cine îmi poate scrie | single-select | everyone, followers, friends, nobody | friends | server | composer / cereri | verificare la creare thread |
| `privacy.dmReadReceipts` | Confirmări de citire | toggle | on/off | on | server | nu trimite/afișează citit dacă off | `message_receipts` |
| `privacy.dmTyping` | Indicator typing | toggle | on/off | on | both | nu emite typing | WebSocket typing ignorat dacă off |
| `privacy.filterComments` | Filtrează comentariile ofensatoare | toggle | on/off | on | server | ascunde automat | clasificare text |
| `privacy.commentKeywordFilter` | Cuvinte blocate în comentarii | listă text | max 100 termeni | gol | server | — | filtru pe comentariile de pe clipurile mele |
| `privacy.allowDownload` | Permite descărcarea clipurilor mele | toggle | on/off | off | server | buton download | watermark + URL doar dacă on |
| `privacy.allowMirror` | Permite Oglindă pe clipurile mele | toggle | on/off | off până la Etapa 14; apoi on | server | CTA Oglindă | `videos.allow_mirror` |
| `privacy.allowQuote` | Permite Citat din clipurile mele | toggle | on/off | off până la Etapa 14; apoi on | server | CTA Citat | `videos.allow_quote` |
| `privacy.allowRepost` | Permite Redistribuire | toggle | on/off | on | server | CTA Redistribuie | Etapa 17 |
| `privacy.allowSoundReuse` | Permite altora să folosească sunetul meu original | toggle | on/off | on | server | CTA Folosește sunetul pe sunetele mele noi | `users.allow_sound_reuse`; clipurile pot override la publish |
| `privacy.whoCanMention` | Cine mă poate menționa | single-select | everyone, followers, nobody | everyone | server | — | validare mențiuni |
| `privacy.whoCanTag` | Cine mă poate eticheta | single-select | everyone, followers, nobody | followers | server | — | validare tag |
| `privacy.blockedAccounts` | Conturi blocate | navigare | listă | gol | server | ascunde conținut | `blocks` |
| `privacy.mutedAccounts` | Conturi pe mute | navigare | listă | gol | server | ascunde din feed/notificări, fără blocare | `mutes` |
| `privacy.personalizedAds` | Reclame personalizate | toggle | on/off | off | server | ads contextuale dacă off | GDPR/DSA; doar 18+; Etapa 21 |
| `ads.whyThisAd` | De ce văd această reclamă | navigare | — | — | server | explicație targeting | Etapa 21 |
| `shop.orderUpdates` | Notificări comenzi Raft | toggle | on/off | on | server | — | Etapa 20 |
| `privacy.personalizedFeed` | Personalizare For You | toggle | on/off | on | server | feed mai puțin personalizat dacă off | ranking folosește doar semnale non-profil + popularitate |

Note:

- Conturile de adolescent au `privacy.whoCanDm` maxim `friends` și nu pot seta `everyone` (**protecție minori**).
- `privacy.personalizedFeed = off` nu oprește semnalele strict necesare securității și anti-abuz.

---

## 4. Notificări

Master și categorii. Push-ul Android mai depinde de permisiunea sistemului; dacă e refuzată, toggle-urile rămân salvate dar clientul arată banner.

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `notif.pushMaster` | Notificări push | toggle | on/off | on | both | înregistrează/șterge token FCM | `device_push_tokens` activ/inactiv |
| `notif.inAppMaster` | Notificări în aplicație | toggle | on/off | on | server | badge inbox | tot se scriu evenimentele; inbox-ul le poate filtra |
| `notif.likes` | Aprecieri | toggle | on/off | on | server | — | skip push, păstrează in-app agregat |
| `notif.comments` | Comentarii | toggle | on/off | on | server | — | idem |
| `notif.commentReplies` | Răspunsuri la comentarii | toggle | on/off | on | server | — | idem |
| `notif.mentions` | Mențiuni și etichete | toggle | on/off | on | server | — | idem |
| `notif.newFollowers` | Urmăritori noi | toggle | on/off | on | server | — | idem |
| `notif.followRequests` | Cereri de urmărire | toggle | on/off | on | server | — | idem |
| `notif.dm` | Mesaje directe | toggle | on/off | on | server | — | idem |
| `notif.dmRequests` | Cereri de mesaje | toggle | on/off | on | server | — | idem |
| `notif.liveFromFollowing` | LIVE de la cei urmăriți | toggle | on/off | on | server | — | fan-out la start LIVE |
| `notif.liveReminders` | Reminder LIVE programat | toggle | on/off | on | server | — | scheduler |
| `notif.studio` | Chamey Studio | toggle | on/off | on | server | — | rapoarte, procesare clip |
| `notif.wallet` | Portofel și plăți | toggle | on/off | on | server | — | tranzacții; unele sunt obligatorii (securitate plată) |
| `notif.points` | Puncte și recompense | toggle | on/off | on | server | — | expirare, reward |
| `notif.moderation` | Moderare și sancțiuni | toggle | on/off | on (nu se poate opri complet pentru sancțiuni) | server | — | notificările de sancțiune sunt obligatorii in-app |
| `notif.security` | Securitate cont | toggle | on/off | on (obligatoriu) | server | — | login nou, parolă, email |
| `notif.followerTransfer` | Transfer de urmăritori | toggle | on/off | on | server | — | invitațiile de transfer se livrează in-app chiar dacă push e off; push respectă toggle-ul |
| `notif.product` | Noutăți produs | toggle | on/off | off | server | — | doar cu consimțământ marketing |
| `notif.quietHoursEnabled` | Ore liniștite | toggle | on/off | off | both | suprimă sunet/heads-up | server poate amâna push non-urgent |
| `notif.quietHoursStart` | Început ore liniștite | time | HH:mm | 22:00 | both | — | timezone user |
| `notif.quietHoursEnd` | Sfârșit ore liniștite | time | HH:mm | 08:00 | both | — | timezone user |
| `notif.sound` | Sunet notificări | toggle | on/off | on | local | canal Android | — |
| `notif.vibration` | Vibrație | toggle | on/off | on | local | canal Android | — |
| `notif.emailDigest` | Rezumat email | single-select | off, weekly | off | server | — | SES; cere email verificat |
| `notif.emailSecurity` | Emailuri de securitate | read-only on | on | on | server | — | obligatorii |

Agregare: like-urile și follow-urile se grupează („Ana și alți 12 ți-au apreciat clipul”) după  primele 3 evenimente / oră.

---

## 5. Preferințe conținut

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `content.interests` | Interese | multi-select | catalog categorii | cele din onboarding | server | — | candidate generation |
| `content.preferredLanguages` | Limbi conținut | multi-select | listă limbi | limba app + en | server | — | boost ranking |
| `content.restrictedMode` | Mod restricționat | toggle | on/off | off; on forțat pentru minori | both | filtrează conținut matur | `videos.maturity` + policy |
| `content.autoplay` | Redare automată | toggle | on/off | on | local | player | — |
| `content.muteOnStart` | Pornește fără sunet | toggle | on/off | off | local | player | — |
| `content.captionsDefault` | Subtitrări implicite | toggle | on/off | off | both | player | preferință |
| `content.captionsTranslate` | Tradu subtitrările în limba app | toggle | on/off | off | both | player | Etapa 16 |
| `content.playbackSpeedDefault` | Viteză redare implicită | single-select | 0.5, 1, 1.5, 2 | 1 | local | player | — |
| `content.clearModeHint` | Indiciu Cadru curat | toggle | on/off | on | local | hint o dată | — |
| `content.filteredWordsFeed` | Cuvinte filtrate în feed | listă | max 50 | gol | server | ascunde clipuri cu termen în descriere | filtru post-rank |
| `content.resetForYou` | Resetează For You | acțiune + confirmare | — | — | server | feed reîncărcat | șterge semnale de personalizare, păstrează securitate |
| `content.notInterestedHistory` | Gestionează „Nu mă interesează” | listă + undo | — | — | server | — | `feed_negative_signals` |
| `content.watchHistory` | Istoric vizionări | toggle pauză + șterge | on/off | on | server | ecran istoric | `watch_events`; pauză oprește scrierea |
| `content.searchHistory` | Istoric căutări | toggle + șterge | on/off | on | both | sugestii | `search_history` |

---

## 6. Portofel & plăți

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `wallet.history` | Istoric tranzacții | navigare | — | — | server | listă | ledger |
| `wallet.withdrawPin` | PIN retragere | acțiune setup/reset | 6 cifre | nesetat | server | obligatoriu la retragere | hash Argon2; lock după eșecuri |
| `wallet.withdrawMfa` | MFA la retragere | read-only required | on | on | server | challenge MFA | nu se poate retrage fără MFA activ |
| `wallet.confirmExpensiveGifts` | Confirmă cadourile scumpe | toggle | on/off | on | both | dialog | prag server oricum |
| `wallet.expensiveGiftThreshold` | Prag confirmare | single-select | 50, 100, 500, 1000 coins | 100 | both | — | validare |
| `wallet.payoutMethod` | Metodă retragere | navigare | IBAN / provider | gol | server | — | tokenizat, nu stocăm date complete card |
| `wallet.kyc` | Verificare identitate | navigare | status | not_started | server | badge | `kyc_cases` |
| `wallet.taxProfile` | Formular fiscal | navigare | status | incomplete | server | badge | `tax_profiles` |
| `wallet.payoutAvailability` | Disponibilitate retragere | read-only | available, waitlist, restricted, blocked | din matrice | server | CTA Retrage | `country_policies` |
| `wallet.amlStatus` | Status verificări AML | read-only | clear, review, hold | clear | server | banner dacă hold | `aml_cases` |
| `wallet.purchaseReceiptsEmail` | Trimite chitanța pe email | toggle | on/off | on | server | — | SES după IAP validat |
| `wallet.hideBalances` | Ascunde soldurile | toggle | on/off | off | local | mască sume | — |

Notificările de plată eșuată, refund și retragere nu pot fi oprite.

---

## 7. LIVE

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `live.defaultGiftsEnabled` | Cadouri active implicit | toggle | on/off | on | server | setup LIVE | flag sesiune |
| `live.defaultWhoCanChat` | Cine poate scrie în chat | single-select | everyone, followers, nobody | everyone | server | setup | enforcement chat |
| `live.slowModeDefault` | Slow mode implicit | single-select | off, 5s, 10s, 30s | off | server | — | chat rate |
| `live.filterChat` | Filtrează chat ofensator | toggle | on/off | on | server | — | moderare text |
| `live.savedModerators` | Moderatori salvați | listă | max 20 | gol | server | precompletați la setup | `live_saved_moderators` |
| `live.autoReplay` | Salvează replay după LIVE | toggle | on/off | on | server | apare pe profil | job IVS recording → S3 |
| `live.replayVisibility` | Vizibilitate replay | single-select | public, followers, private | public | server | — | ACL |
| `live.notifyFollowersOnStart` | Anunță urmăritorii când pornesc LIVE | toggle | on/off | on | server | — | fan-out |
| `live.allowGuestRequests` | Cereri de guest pe LIVE | toggle | on/off | off | server | UI guest | IVS real-time dacă e activ **[DESCHIS]** Q-LIVE-03 |
| `live.hideViewerCount` | Ascunde numărul de spectatori | toggle | on/off | off | server | UI host | tot se colectează analytics |

---

## 8. Chamey Studio

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `studio.timezone` | Fus orar programări | single-select | IANA TZ | timezone dispozitiv | server | calendar | `scheduled_posts.timezone` |
| `studio.emailWeeklyReport` | Raport săptămânal email | toggle | on/off | off | server | — | SES; analytics |
| `studio.defaultVisibility` | Vizibilitate implicită clip nou | single-select | public, followers, private | public | both | publish form | — |
| `studio.defaultAllowComments` | Comentarii implicite | toggle | on/off | on | both | publish form | — |
| `studio.watermarkDownloads` | Watermark la descărcare | toggle | on/off | on | server | — | MediaConvert overlay dacă download permis |
| `studio.autoCaptions` | Generează subtitrări automat | toggle | on/off | on | server | editor cue-uri | AWS Transcribe EN+RO, Etapa 5 |
| `studio.defaultAllowSoundReuse` | Refolosire sunet implicită la clip nou | toggle | on/off | urmează `privacy.allowSoundReuse` | both | publish form | override per video |
| `studio.commentInboxAlerts` | Alerte comentarii noi pe clipurile mele | toggle | on/off | on | server | — | notificări Studio |

---

## 9. Accesibilitate

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `a11y.reduceMotion` | Reduce animațiile | toggle | on/off | urmează sistemul | local | motion tokens reduse | — |
| `a11y.highContrast` | Contrast ridicat | toggle | on/off | off | local | temă high-contrast | — |
| `a11y.largerText` | Text mai mare în app | slider | 100–130% peste sistem | 100% | local | typography scale | — |
| `a11y.captions` | Subtitrări | toggle | on/off | off | both | player | — |
| `a11y.captionsStyle` | Stil subtitrări | single-select | default, large, high_contrast | default | local | overlay | — |
| `a11y.haptic` | Feedback haptic | toggle | on/off | on | local | like, record, gift | — |
| `a11y.screenReaderHints` | Indicii TalkBack extinse | toggle | on/off | on | local | contentDescription | — |
| `a11y.disableAutoplay` | Oprește autoplay | toggle | on/off | off | local | player cere tap | — |
| `a11y.tts` | Voce din text | toggle | on/off | off | local | citește overlay/comentarii | Etapa 16 |

---

## 10. Limbă

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `locale.appLanguage` | Limba aplicației | single-select | system, en, ro (+ locale-uri viitoare din catalog) | system | both | resurse UI | `users.locale` pentru emailuri și notificări |
| `locale.fallback` | Limbă de rezervă | read-only | en | en | server | dacă lipsește o cheie | catalog i18n |
| `locale.dateFormat` | Format dată | read-only | din locale | locale | local | UI | — |
| `locale.timezone` | Fus orar | single-select | IANA | dispozitiv | server | ore notificări, programări | scheduling, quiet hours |

---

## 11. Stocare & cache

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `storage.playbackQuality` | Calitate redare | single-select | auto, data_saver, high | auto | local | ABR player | — |
| `storage.prefetch` | Preîncarcă clipuri | single-select | off, wifi_only, always | wifi_only | local | prefetch player | — |
| `storage.cacheLimitMb` | Limită cache | single-select | 200, 500, 1024, 2048 | 500 | local | LRU cache | — |
| `storage.clearCache` | Șterge cache | acțiune | — | — | local | eliberează spațiu; nu șterge drafturi | — |
| `storage.clearDrafts` | Șterge drafturi locale | acțiune + confirmare | — | — | local | ireversibil local | drafturile cloud rămân dacă există |
| `storage.uploadOnWifiOnly` | Upload doar pe Wi-Fi | toggle | on/off | off | local | coadă upload | — |
| `storage.downloadOnWifiOnly` | Descărcări doar pe Wi-Fi | toggle | on/off | on | local | download | — |
| `storage.showCacheSize` | Spațiu folosit | read-only | MB | calculat | local | afișare | — |

---

## 12. Date personale / confidențialitate (GDPR și regimuri locale)

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `gdpr.consent.necessary` | Necesare | read-only on | on | on | server | — | temei contract/obligație legală |
| `gdpr.consent.functional` | Funcționale | toggle | on/off | on | server | cache preferințe extra | jurnal consimțământ |
| `gdpr.consent.analytics` | Analitice | toggle | on/off | off | server | SDK analytics | jurnal; ingest oprit dacă off |
| `gdpr.consent.personalization` | Personalizare avansată | toggle | on/off | off până la alegere; onboarding cere alegere | server | For You | jurnal; ranking |
| `gdpr.consent.marketing` | Marketing | toggle | on/off | off | server | — | SES marketing; push produs |
| `gdpr.export` | Exportă datele mele | acțiune | — | — | server | status cerere | job portabilitate |
| `gdpr.delete` | Șterge contul | acțiune | — | — | server | pending | job ștergere |
| `gdpr.consentLog` | Jurnal consimțământ | navigare read-only | listă | — | server | listă | `consent_events` |
| `gdpr.doNotSell` | Nu vinde / nu partaja datele | toggle | on/off | on (nu vindem) | server | obligatoriu vizibil în US | flag legal; partenerii ads respectă |
| `privacy.regime` | Regim de confidențialitate | read-only | GDPR_EU, UK_GDPR, CCPA_CPRA, LGPD, … | din țară | server | texte consimțământ | `country_policies.privacy_regime` |
| `gdpr.adPersonalization` | Personalizare reclame | toggle | on/off | off | server | — | legat de marketing consent |

Fiecare schimbare de consimțământ scrie un rând în `consent_events` cu versiunea politicii, timestamp, sursă (onboarding, settings, banner) și user agent.

---

## 13. Suport & legal

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `support.helpCenter` | Centru de ajutor | navigare | URL | — | local | Custom Tab | — |
| `support.contact` | Contactează suportul | formular | categorie + mesaj | — | server | ticket | `support_tickets` |
| `support.reportProblem` | Raportează o problemă | formular | — | — | server | — | ticket + request id |
| `legal.terms` | Termeni și condiții | navigare | versiune + țară + locale | — | server | WebView | `legal_documents` |
| `legal.privacy` | Politica de confidențialitate | navigare | versiune + regim + locale | — | server | WebView | idem |
| `legal.community` | Ghidul comunității | navigare | versiune + locale | — | server | WebView | idem |
| `legal.licenses` | Licențe open source | navigare | — | — | local | listă | — |
| `legal.appVersion` | Versiune aplicație | read-only | semver + build | — | local | afișare | remote config min version |
| `support.logout` | Deconectare | acțiune + confirmare | — | — | both | șterge tokeni locali | revoke sesiunea curentă |

---

## 13b. Timp și familie

| ID | Setare | Control | Valori | Implicit | Persistenta | Impact client | Impact backend |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `wellbeing.dailyLimitMin` | Limită zilnică | single-select | off, 30, 60, 90, 120 | off; 60 pentru 16–17 | both | ecran pauză | Etapa 18 |
| `wellbeing.breakReminderMin` | Pauză după | single-select | off, 20, 40, 60 | off | local | reminder | — |
| `wellbeing.sleepReminder` | Reminder seară | time | HH:mm sau off | off | both | notificare locală | — |
| `family.pairing` | Legătură familie | navigare | — | nelegat | server | controale părinte | Etapa 18 |

---

## 14. Setări care nu apar în UI dar există în model

| ID | Rol |
| --- | --- |
| `internal.feedSessionId` | sesiune ranking |
| `internal.lastFeedTab` | For You / Following |
| `internal.lastKnownConsentVersion` | re-prompt dacă politica s-a schimbat material |
| `internal.minorMode` | derivat din vârstă și `min_app_age` pe țară, nu e toggle liber |
| `internal.sanctionFlags` | restricții impuse de moderare; UI le arată ca stare, nu ca preferință |
| `internal.intlSanctionHold` | hold sancțiuni internaționale; nu e preferință |
| `internal.walletAgeGate` | 18+ derivat; portofelul nu se deblochează din setări |

---

## 15. Sincronizare și conflicte

1. La login, clientul face `GET /v1/me/settings` și înlocuiește cache-ul server-backed.
2. Toggle-urile locale se aplică imediat.
3. Toggle-urile server se aplică optimist; la eșec revin și arată snackbar.
4. Offline: setările locale se salvează; setările server se pun în coadă și se trimit la reconectare, exceptând GDPR, ștergere cont, PIN, KYC, metode de plată — acestea cer rețea.
5. Minor mode și sancțiunile câștigă în fața preferințelor utilizatorului.

---

## 16. Criterii de acceptanță

- Fiecare ID din acest inventar există în API sau este marcat `local`.
- Valorile implicite coincid cu seed-ul de backend.
- Setările de minori, vârstă portofel, sancțiuni comunitate și hold sancțiuni internaționale nu pot fi ocolite din client.
- PIN-ul de retragere și MFA la retragere nu pot fi dezactivate.
- Opt-out-ul de refolosire sunet blochează utilizările noi; clipurile deja publicate rămân, cu excepția block-ului global / copyright.
- Schimbarea țării reevaluează politicile înainte de a permite payout.
- Schimbarea unui consimțământ produce un eveniment de jurnal, nu doar un update in-place.
