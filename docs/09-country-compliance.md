# 09 — Cerințe pe țări (compliance global)

Chamey se lansează **global**. Regulile de vârstă, confidențialitate, taxe, KYC, AML, sancțiuni și payout nu sunt hardcodate pe o singură țară. Sursa de adevăr este **matricea de politici pe țară** (`country_policies` + reguli derivate), aplicată server-side. Clientul doar afișează ce permite politica țării utilizatorului.

Acest document completează GDPR din specificațiile de ecrane, setări, DB și API. Textele legale finale rămân în sarcina consilierului juridic; aici sunt cerințele de produs și sistem.

---

## 1. Principii

1. **Țara de politică** (`policy_country`) se determină din: țara declarată la înregistrare, țara contului Google Play, istoricul recent de utilizare. Dacă semnalele diferă, se aplică regula **cea mai restrictivă** pentru vârstă, portofel și payout.
2. **Minimul global:** 16+ pentru aplicație, 18+ pentru portofel, monetizare și retragere. Unde legea locală cere mai mult, matricea ridică pragul.
3. **Fail closed:** dacă țara nu e în matrice sau screening-ul de sancțiuni e indisponibil, portofelul și payout-ul rămân blocate; feed-ul public poate continua doar dacă politica implicită `ROW_DEFAULT` o permite.
4. **Nicio retragere** fără KYC aprobat, screening sancțiuni curat, țară cu payout disponibil și verificări AML.
5. Datele primare stau în **eu-central-1**. Transferurile către procesatori din afara SEE (Google Play, FCM, vendor KYC) se documentează în politica de confidențialitate a țării/regimului aplicabil.

---

## 2. Determinarea țării și a regimului

| Semnal | Folosire |
| --- | --- |
| `declared_country` | țara aleasă la signup / setări cont |
| `play_country` | țara contului Google Play, la IAP și payout |
| `last_seen_country` | derivat din IP, semnal auxiliar |
| `policy_country` | rezultatul regulii celei mai restrictive |

Regimuri de confidențialitate (un user poate intra sub mai multe):

| Cod | Regim | Exemple |
| --- | --- | --- |
| `GDPR_EU` | GDPR UE/SEE | RO, DE, FR, IT, ES, PL, NL, IE… |
| `UK_GDPR` | UK GDPR + DPA 2018 | GB |
| `CCPA_CPRA` | CCPA/CPRA | US-CA |
| `US_STATE` | alte legi statale US de confidențialitate | VA, CO, CT, UT… (listă versionată) |
| `LGPD` | LGPD | BR |
| `PIPEDA` | PIPEDA / legi provinciale | CA |
| `APPI` | APPI | JP |
| `ROW_DEFAULT` | minim contractual Chamey + legi locale aplicabile | restul țărilor permise |

UI, notificări și documente legale se livrează pe `locale` + `policy_country`. La lansare: **EN + RO**; catalogul de locale este extensibil fără schimbare de schemă.

---

## 3. Vârstă

| Capabilitate | Prag global | Ajustare locală |
| --- | --- | --- |
| Creare cont / folosire app | 16+ | matricea poate ridica la 17 sau 18 |
| Cont adolescent | 16–17 | restricții DM, LIVE host, personalizare, descărcări |
| Portofel: cumpărare coins, cadouri | 18+ | unele țări pot cere 18+ chiar dacă app e 16+; nu se coboară sub 18 |
| Monetizare / acumulare diamonds cu payout | 18+ | idem |
| Retragere | 18+ | idem |
| Găzduire LIVE | 18+ | vezi eligibilitate LIVE |

Sub pragul țării: înregistrarea este blocată (`SCR-AGE-GATE`).  
Între pragul app și 18: cont adolescent, fără portofel.  
Data nașterii nu se schimbă liber după verificare.

`age_band` derivat:

- `blocked` — sub `min_app_age`
- `teen` — `min_app_age` ≤ vârstă < 18
- `adult` — 18+

---

## 4. Confidențialitate pe regim

Toate regimurile primesc: acces, rectificare, ștergere, export, jurnal de consimțământ, minimizare.

| Drept / obligație | GDPR_EU / UK_GDPR | CCPA_CPRA / US_STATE | LGPD | ROW_DEFAULT |
| --- | --- | --- | --- | --- |
| Temei legal documentat | da | notice at collection | da | notice |
| Consimțământ analytics/marketing | opt-in | opt-out „Do Not Sell/Share” vizibil | opt-in unde cere legea | opt-in pentru marketing |
| Portabilitate | da | da, unde aplicabil | da | da (export Chamey) |
| Termen răspuns cereri | 30 zile (extensibil legal) | 45 zile CPRA | 15 zile LGPD pentru unele cereri | 30 zile |
| DPO / reprezentant | dacă e cerut | n/a | encarregado dacă e cerut | contact privacy |
| Transfer extra-SEE | SCC + TIA | n/a | clauze LGPD | documentat |

Ecranul de consimțământ (`SCR-CONSENT`) își schimbă categoriile și textele după `privacy_regime`. Setarea `gdpr.doNotSell` rămâne vizibilă global; în US este obligatorie ca mecanism „Do Not Sell or Share”.

Cereri: `privacy_requests` (înlocuiește conceptual `gdpr_requests`, păstrând tipurile export/delete/restrict/rectify/opt_out_sale).

---

## 5. Taxe

### 5.1 Achiziții digitale (coins)

- Prețul din Google Play include sau adaugă TVA/VAT/GST/sales tax după țara cumpărătorului, conform regulilor Play.
- Chamey stochează `tax_country`, `tax_amount_micros`, `currency_fiat` pe `iap_purchases` din payload-ul verificat.
- Factura/chitanța către utilizator: Google Play; Chamey poate trimite confirmare email cu suma coins, nu un document fiscal inventat.
- Obligațiile de înregistrare TVA OSS / UK VAT / alte regimuri se confirmă cu contabilul (**[DESCHIS]** Q-MON-08). Sistemul păstrează datele necesare raportării.

### 5.2 Creatori (payout)

- Înainte de prima retragere: formular fiscal pe țară (`tax_profiles`): rezidență fiscală, TIN/CNP/SSN/echivalent, status persoană fizică/juridică.
- Rețineri (`withholding`) unde legea o cere: suma netă și reținerea apar în `withdrawals` și în istoric.
- Raportare anuală/periodică către autorități: export din `payout_tax_reports`, nu din solduri live.
- Utilizatorul vede statusul formularului în Setări → Portofel & plăți.

---

## 6. KYC

KYC este obligatoriu înainte de:

- prima retragere;
- depășirea pragului de diamonds acumulate / plătite definit în matrice (`kyc_trigger_fiat_micros`);
- orice flag AML care cere verificare.

Niveluri:

| Nivel | Când | Ce se colectează |
| --- | --- | --- |
| `none` | user 18+ fără payout | nimic KYC |
| `basic` | apropiere de prag | nume legal, dată naștere, țară, adresă |
| `full` | payout sau prag depășit | document, liveness dacă vendorul cere, PEP self-declaration |

Documentele stau la vendor / S3 KYC privat. În Aurora: status, pointeri, timestamps.  
Respingerea KYC blochează payout, nu șterge automat contul.  
Furnizor confirmat: **Sumsub** pentru KYC și screening sancțiuni.

Ecrane: `SCR-WALLET-KYC`, plus `SCR-WALLET-TAX` pentru formularul fiscal.

---

## 7. AML (anti-spălare de bani)

Monitorizare pe ledger, IAP, cadouri și retrageri:

| Regulă | Exemplu de prag (configurabil în matrice) | Acțiune |
| --- | --- | --- |
| Viteză cumpărare coins | sumă fiat / 24 h peste `aml_iap_daily_micros` | hold review |
| Cadouri circulare | același grup trimite/primește repetat | flag + freeze payout |
| Retrageri fragmentate | multe withdrawal sub prag într-o fereastră | hold |
| Schimbare bruscă țară + payout | `policy_country` schimbat recent | re-KYC |
| Cont nou + payout mare | vechime < N zile | hold |
| Chargeback | orice chargeback | `wallet_risk`, coins hold |

Tabele: `aml_rules`, `aml_alerts`, `aml_cases`.  
Un caz AML deschis blochează retragerea. Soldul nu se confiscă automat; decizia e umană + audit.

Limite implicite; valorile finale sunt **Blocante pentru lansare — contabil & jurist** (Q-MON-09):

- payout minim: echivalent 50 EUR
- hold payout: 14 zile de la acumularea diamonds
- max payout / zi / user: echivalent 2.000 EUR, ajustabil pe țară

---

## 8. Sancțiuni

Screening la: signup (țară), KYC, adăugare metodă payout, fiecare retragere, și periodic pe creatorii cu sold diamonds.

Liste: **OFAC**, **UE**, **ONU**, plus liste UK dacă `policy_country = GB`.  
Vendor confirmat: **Sumsub**. Screening OFAC, UE, ONU, UK HMT, plus liste naționale din preset-ul Sumsub. Clientul nu ține liste.

Rezultate:

| Rezultat | Efect |
| --- | --- |
| `clear` | continuă |
| `possible_match` | hold, review uman |
| `confirmed_match` | blocare portofel + payout; conținutul social poate fi restricționat după politică |
| `sanctioned_country` | app poate fi indisponibilă sau read-only; payout interzis |

Țările/entitățile sancționate nu apar ca payout disponibile. WAF poate bloca geo pentru țările din `country_policies.app_access = blocked`.

Tabele: `sanctions_screenings`, `sanctions_matches`.  
Atenție: `sanctions` din moderare (avertismente comunitate) este alt domeniu. În DB, sancțiunile internaționale folosesc prefixul `intl_sanction_*` / `sanctions_screenings`.

---

## 9. Disponibilitate payout pe țară

`country_policies.payout_availability`:

| Valoare | Semnificație | UI |
| --- | --- | --- |
| `available` | retragere permisă după KYC/AML/tax | CTA Retrage activ |
| `waitlist` | acumulare diamonds permisă, payout încă nu | mesaj „Retragerea nu e disponibilă încă în țara ta” |
| `restricted` | payout interzis (sancțiuni, lipsă rails, legal) | fără CTA retragere; diamonds rămân în ledger |
| `blocked` | țară sancționată / app blocked | portofel indisponibil |

Acumularea de diamonds poate fi permisă când payout e `waitlist`, ca să nu piardă creatorul istoricul; retragerea nu.  
Coins cumpărați rămân utilizabili pe cadouri dacă `wallet_availability = available`.

Seed inițial (de validat juridic/financiar, nu listă exhaustivă de lansare):

| Țară | App | Payout | Note |
| --- | --- | --- | --- |
| RO, DE, FR, IT, ES, NL, IE, PL, AT, BE, PT, SE, DK, FI | allowed, 16+ | waitlist până la validare juridică; apoi available | Stripe+Sumsub, GDPR_EU |
| GB | allowed, 16+ | waitlist până la validare juridică | Stripe+Sumsub, UK_GDPR |
| US | allowed, 16+ | waitlist până la validare juridică | Stripe+Sumsub, tax |
| BR | allowed, 16+ | waitlist | Sumsub da; Stripe Connect payout nu pe lista standard |
| CA | allowed, 16+ | waitlist până la validare juridică | Stripe+Sumsub |
| JP | allowed, 16+ | waitlist | Sumsub da; Stripe Connect payout nu pe lista standard |
| Țări sancționate (listă versionată OFAC/UE/ONU) | blocked | blocked | screening |
| Restul | allowed dacă nu e blocked | waitlist implicit | ROW_DEFAULT |

**Regulă confirmată:** payout `available` doar dacă țara e acceptată de **Stripe Connect** și **Sumsub** și e **validată juridic**. Până la validarea juridică, țările vendor-eligible rămân `waitlist`.

### Acoperire Stripe Connect (payout)

Connect cross-border payouts, documentație Stripe: platforma și connected account trebuie să fie în:

AU, AT, BE, BG, CA, HR, CY, CZ, DK, EE, FI, FR, DE, GR, HU, IE, IT, LV, LI, LT, LU, MT, NL, NO, PL, PT, RO, SG, SK, SI, ES, SE, CH, GB, US.

Stripe acceptă plăți/platformă și în alte țări (ex. BR, JP, MX, AE, NZ), dar payout-ul Connect standard către connected accounts urmează lista de mai sus. Țările din afara listei: `waitlist` până la un rail alternativ aprobat.

Sursa se reconfirmă la implementare: `https://docs.stripe.com/connect/cross-border-payouts`.

### Acoperire Sumsub

- KYC: documente din **220+** țări și teritorii.
- Sancțiuni/AML: **240+** țări și teritorii; liste OFAC, UN, EU, HMT/UK, DFAT și liste naționale.
- O țară poate trece KYC Sumsub și totuși să nu aibă payout, dacă Stripe Connect nu o acoperă.

### Țări candidate payout la lansare

Intersecția Stripe Connect ∩ Sumsub, **în așteptarea validării juridice**:

RO, DE, FR, IT, ES, NL, IE, PL, AT, BE, PT, SE, DK, FI, GR, HU, CZ, BG, HR, CY, EE, LV, LT, LU, MT, SK, SI, GB, US, CA, AU, SG, CH, NO, LI.

BR, JP, MX și restul lumii: app allowed dacă nu e blocked; payout `waitlist`.  
Țări sancționate: `blocked`.

---

## 9b. Drepturi muzicale

Regulă confirmată: **fără muzică protejată fără licență**.

- v1 nu oferă bibliotecă comercială nelicențiată.
- Sunetul original al unui clip poate fi refolosit doar dacă autorul permite și fingerprint-ul e `clear` sau `licensed`.
- Match protejat: clipul nu se publică sau pista se mute; utilizatorul poate contesta cu dovadă de drepturi.
- SLA copyright/sunete: 24 h.
- Detalii produs: pagina sunetului, opt-out, block global — `01`, `04`, `05`.

---

## 10. Matrice — câmpuri minime `country_policies`

- `country_code` PK
- `app_access` (`allowed`,`restricted`,`blocked`)
- `min_app_age`, `min_wallet_age`, `min_payout_age`, `min_live_host_age`
- `privacy_regime`
- `wallet_availability`, `payout_availability`
- `kyc_required_for_payout` (true)
- `kyc_trigger_fiat_micros`
- `payout_min_fiat_micros`, `payout_daily_max_fiat_micros`
- `aml_iap_daily_micros`
- `tax_vat_mode` (`play_collected`,`chamey_review`)
- `withholding_required`
- `legal_pack_id`
- `version`, `effective_from`, `effective_to`

Orice schimbare de politică este versionată și auditată.

---

## 11. Impact pe module

| Modul | Comportament |
| --- | --- |
| Conturi | age gate și legal pack după `policy_country` |
| Portofel | 18+, țară wallet available, taxe Play |
| Payout | matrice + KYC + tax + AML + sancțiuni |
| LIVE host | 18+, telefon verificat, 30 zile, 1.000 urmăritori, țară allowed |
| Sunete | fingerprint + opt-out + fără muzică nelicențiată |
| Setări | limbă, țară, formulare fiscale, Do Not Sell, KYC status |
| Notificări | locale user + texte compliance |
| GDPR/privacy | drepturi după regim, același export/ștergere |
| Moderare | statement of reasons și DSA unde `GDPR_EU` |

---

## 12. Ecrane și API

Ecrane noi sau extinse: `SCR-COUNTRY-GATE`, `SCR-AGE-GATE`, `SCR-WALLET-TAX`, `SCR-WALLET-PAYOUT-UNAVAILABLE`, `SCR-SANCTIONS-HOLD`, `SCR-SETTINGS-COUNTRY`.

API: `GET /v1/compliance/policy`, `GET /v1/wallet/eligibility`, `POST /v1/wallet/tax-profile`, `GET /v1/legal/{docType}?locale=&country=`.

Detalii în `01-screens-spec.md`, `04-database-schema.md`, `05-api-spec.md`.

---

## 12b. Raft și Semnal

### Raft (Etapa 20)

- Disponibil doar în țări cu e-commerce validat juridic; altfel `shop_availability = blocked`.
- Informații precontractuale, preț cu TVA, dreptul de retragere, retur, contact merchant.
- Minori: fără checkout. Cumpărătorul Raft e 18+.
- DSA / consumer law UE: trasabilitate trader, ranking produse, reclamații.

### Semnal (Etapa 21)

- Etichetă **Sponsorizat** obligatorie.
- Ads personalizate doar cu consimțământ și doar 18+.
- Minori: fără ads personalizate; eventual contextuale, dacă juristul permite.
- „De ce văd această reclamă” și opt-out.
- DSA: registru ads, targeting transparency.
- Facturare advertiser separată de coins; TVA pe servicii ads după țară.

---

## 13. Ce rămâne de confirmat

- Domeniul final (nu schimbă matricea).
- Validarea juridică a țărilor candidate de payout.
- Launch blockers: AML final, taxe, entitate, DPO, texte legale.
- Vendor fingerprint audio (ACRCloud propus).
