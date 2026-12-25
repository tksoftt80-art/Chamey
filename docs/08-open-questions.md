# 08 — Decizii confirmate și întrebări deschise

Etapa 1 **nu** începe până când proprietarul scrie explicit **„Aprobat”**.

---

## 1. Decizii confirmate

| # | ID | Decizie | Status |
| --- | --- | --- | --- |
| 1 | Q-PROD-08b | Domeniul final | **De confirmat** — singura decizie tehnică minoră rămasă deschisă |
| 2 | Q-TECH-09b | Alerte buget AWS: **100 / 300 / 500 USD**, email proprietar, configurabile în Budgets/CDK | **Confirmat** |
| 3 | Q-TECH-10 / Q-LEG-11 | **Stripe Connect** payout; **Sumsub** KYC + screening sancțiuni | **Confirmat** |
| 4 | Q-LEG-12 | Payout la lansare doar în țările acceptate de Stripe Connect + Sumsub **și** validate juridic | **Confirmat** |
| 5 | Q-MON-08 / Q-MON-09 | Praguri AML finale și confirmare fiscală/TVA | **Blocante pentru lansare — contabil & jurist** |
| 6 | Q-LEG-02 / Q-LEG-09 | Entitate juridică, DPO, redactarea textelor legale | **Blocante pentru lansare — contabil & jurist** |
| 7 | Q-MON-01…05 | Pachete coins, rată diamonds, split 50/50, coins cumpărați nu expiră, PIN obligatoriu la retragere | **Confirmat** |
| 8 | Q-LIVE-01 | LIVE: 18+, telefon verificat, cont ≥ 30 zile, ≥ 1.000 urmăritori | **Confirmat** |
| 9 | Q-FT-02 / Q-FT-05 | Transfer: expiră în 14 zile, anulare cât e pending, max 1 transfer / 6 luni | **Confirmat** |
| 10 | Q-TECH-02 / Q-LEG-08 / Q-TECH-11 / Q-TECH-13 | MFA opțional pe cont, obligatoriu la retrageri; fără muzică protejată fără licență; SLA moderare; CDK TypeScript | **Confirmat** |

Decizii anterioare rămân confirmate: lansare globală EN+RO, 8 min / 1 h / 8 GB, LIVE+portofel în v1, `eu-central-1`, `app.chamey.android`, monorepo, 16+/18+.

### Model portofel confirmat

Pachete (preț de referință EUR; Play localizează):

| Product | Coins | Bonus | Total | EUR |
| --- | --- | --- | --- | --- |
| `coins_70` | 70 | 0 | 70 | 0,99 |
| `coins_350` | 350 | 15 | 365 | 4,99 |
| `coins_700` | 700 | 50 | 750 | 9,99 |
| `coins_1400` | 1.400 | 150 | 1.550 | 19,99 |
| `coins_3500` | 3.500 | 500 | 4.000 | 49,99 |
| `coins_7000` | 7.000 | 1.200 | 8.200 | 99,99 |

- ~100 coins ≈ 1 EUR preț de listă înainte de taxa locală.
- Cadou: **50% creator / 50% platformă**. 100 coins → **50 diamonds** creator.
- **100 diamonds = 1,00 EUR** la payout, înainte de rețineri fiscale.
- Coins cumpărați nu expiră. Coins promo pot expira, marcați distinct.

### SLA moderare confirmat

| Nivel | Exemple | SLA prim răspuns / acțiune |
| --- | --- | --- |
| Critic | CSAM, pericol iminent, siguranță | **1 oră**, 24/7 |
| Copyright / sunete | fingerprint match, raport copyright, block sunet | **24 ore** |
| Standard | spam, hărțuire, nuditate non-critică | **48 ore** |
| Apeluri | contestații sancțiuni / copyright | **72 ore** |

---

## 2. Rămase deschise sau launch blockers

### De confirmat (tehnic minor)

#### Q-PROD-08b — Domeniu final
**De confirmat.** ApplicationId e confirmat. Până la domeniu, API-ul e documentat ca `api.<domeniu-confirmat>`.

### Blocante pentru lansare — contabil & jurist

Nu blochează Etapa 1 tehnică. Blochează lansarea publică.

- **Q-MON-09** praguri AML finale (docs păstrează propunerea 50 EUR min, hold 14 zile, 2.000 EUR/zi)
- **Q-MON-08** TVA/VAT, OSS, facturare, rețineri
- **Q-LEG-02** entitate juridică, sediu, DPO
- **Q-LEG-09** cine redactează Termeni, Privacy, Community, KYC, payout, copyright
- Validarea juridică a țărilor de payout (decizia 4)

### Nuanțe rămase

- Q-PROD-04 follow hashtag — nu în v1
- Q-PROD-05 Oglindă/Citat — specificate; UI în Etapa 14, nu în v1
- Q-PROD-06 drafturi cloud — local v1
- Q-PROD-07 temă — dark implicit
- Q-PROD-09 cont business — nu în v1
- Q-PROD-10 download — off default
- Q-MON-06 refund/chargeback — recomandare `wallet_risk`
- Q-LIVE-02…06 detalii LIVE secundare
- Q-FT-01, Q-FT-03, Q-FT-04, Q-FT-06, Q-FT-07, Q-FT-08 — restul regulilor de transfer; 14 zile, anulare pending și 1/6 luni sunt confirmate
- Q-LEG-03 grație ștergere 14 zile
- Q-LEG-04 retenție
- Q-LEG-05 temeiuri
- Q-LEG-07 DSA
- Q-TECH-06 Subtitrări vii — Transcribe EN+RO în Etapa 5 / v1; traducerea în Etapa 16
- Q-TECH-07 căutare
- Q-TECH-08 ranking euristic
- Q-TECH-12 RPO/RTO
- Vendor fingerprint audio: ACRCloud propus, Audible Magic alternativă — de confirmat operațional, nu blochează Etapa 1

---

## 3. Înainte de „Aprobat”

Singura decizie tehnică minoră deschisă: **domeniul**.

Launch blockers 5–6 se lucrează în paralel cu implementarea, dar store-ul public nu iese fără ele.

---

## 4. Jurnal de decizii

| ID | Decizie | Data | Cine |
| --- | --- | --- | --- |
| Q-PROD-08b | Domeniu de confirmat | 2026-12-25 | proprietar |
| Q-TECH-09b | Budgets 100/300/500 USD | 2026-12-25 | proprietar |
| Q-TECH-10 | Sumsub KYC + sancțiuni | 2026-12-25 | proprietar |
| Q-MON-03 | Stripe Connect payout | 2026-12-25 | proprietar |
| Q-LEG-12 | Payout doar vendor + validare juridică | 2026-12-25 | proprietar |
| Q-MON-01 | Pachete coins documentate | 2026-12-25 | proprietar |
| Q-MON-02 | 50/50; 100 diamonds = 1 EUR | 2026-12-25 | proprietar |
| Q-MON-04 | PIN obligatoriu la retragere | 2026-12-25 | proprietar |
| Q-MON-05 | Coins cumpărați nu expiră | 2026-12-25 | proprietar |
| Q-LIVE-01 | 18+, telefon, 30 zile, 1.000 urmăritori | 2026-12-25 | proprietar |
| Q-FT-02 | Expirare 14 zile | 2026-12-25 | proprietar |
| Q-FT-05 | 1 transfer / 6 luni; anulare pending | 2026-12-25 | proprietar |
| Q-TECH-02 | MFA opțional cont, obligatoriu retragere | 2026-12-25 | proprietar |
| Q-LEG-08 | Fără muzică protejată fără licență | 2026-12-25 | proprietar |
| Q-TECH-11 | SLA 1h / 24h / 48h / 72h | 2026-12-25 | proprietar |
| Q-TECH-13 | CDK TypeScript | 2026-12-25 | proprietar |
| Q-MON-08/09, Q-LEG-02/09 | Launch blockers contabil & jurist | 2026-12-25 | proprietar |
