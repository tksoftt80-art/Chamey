# Chamey

Monorepo pentru aplicația Android Chamey.

| Folder | Rol |
| --- | --- |
| [`docs/`](./docs/) | Specificația de produs și tehnică (Etapa 0) |
| [`android/`](./android/) | Aplicație Android, Kotlin + Jetpack Compose, `app.chamey.android` |
| [`backend/`](./backend/) | API TypeScript pe AWS Lambda |
| [`infra/`](./infra/) | AWS CDK TypeScript, mediu `test`, `eu-central-1` |

Etapa curentă: **Etapa 1 — Fundație**. Etapa 2 (conturi, login, profil) nu este implementată.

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
