# Chamey

Monorepo pentru aplicația Android Chamey.

| Folder | Rol |
| --- | --- |
| [`docs/`](./docs/) | Specificația de produs și tehnică (Etapa 0) |
| [`android/`](./android/) | Aplicație Android, Kotlin + Jetpack Compose, `app.chamey.android` |
| [`backend/`](./backend/) | API TypeScript pe AWS Lambda |
| [`infra/`](./infra/) | AWS CDK TypeScript, mediu `test`, `eu-central-1` |

Etapa curentă: **Etapa 2 — Conturi și autentificare**. Feed, upload, LIVE și portofel nu sunt implementate.

## Cerințe

- Node.js 22+
- JDK 17 sau 21
- Android SDK 35

## Comenzi

```bash
# Backend
cd backend && npm ci && npm test && npm run build

# Infrastructură (synth, fără deploy)
cd infra && npm ci && npm test && npx cdk synth -c env=test -c budgetAlertEmail="$AWS_BUDGET_ALERT_EMAIL"

# Android
cd android && ./gradlew testDebugUnitTest lintDebug assembleDebug
```

APK debug: `android/app/build/outputs/apk/debug/app-debug.apk`.

## AWS

Deploy-ul pe mediul `test` folosește OIDC din GitHub Actions, fără chei statice. Pașii de acces sunt în [`docs/11-etapa-1-aws-access.md`](./docs/11-etapa-1-aws-access.md).

Nicio cheie de semnare, parolă sau secret AWS nu aparține acestui repository.

Pentru APK-uri de test cu aceeași semnătură la fiecare build, setează în GitHub Actions secretele `CHAMEY_TEST_KEYSTORE_BASE64`, `CHAMEY_TEST_KEYSTORE_PASSWORD`, `CHAMEY_TEST_KEY_ALIAS` și `CHAMEY_TEST_KEY_PASSWORD`. Fără ele, CI folosește keystore-ul debug implicit.
