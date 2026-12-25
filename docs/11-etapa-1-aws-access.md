# 11 — Acces AWS sigur pentru Etapa 1

Acest ghid este pentru proprietarul contului AWS al firmei. Nu trimite chei de acces, parole sau fișiere `.pem` în chat, email sau repository.

Etapa 1 folosește:

- regiunea `eu-central-1`
- mediul `test`
- GitHub Actions cu OIDC (`aws-actions/configure-aws-credentials`)
- secretul GitHub `AWS_TEST_ROLE_ARN`
- variabila GitHub `AWS_BUDGET_ALERT_EMAIL`

## Ce nu trebuie făcut

- Nu crea un IAM user cu access key pentru agent sau pentru GitHub Actions.
- Nu lipi `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` în chat.
- Nu comite `.env`, chei, keystore sau parole.
- Nu da `AdministratorAccess` unui user static.

## Pas cu pas

### 1. Intră în contul AWS al firmei

Folosește IAM Identity Center (sau consola AWS) cu utilizatorul tău de owner. Activează MFA.

### 2. Alege regiunea Frankfurt

În consolă, setează regiunea **Europe (Frankfurt) `eu-central-1`**.

### 3. Instalează uneltele doar pe calculatorul tău (opțional, pentru bootstrap)

Ai nevoie de AWS CLI v2, Node.js 22 și acces deja autentificat:

```bash
aws sts get-caller-identity
```

Dacă această comandă cere chei, oprește-te și configurează IAM Identity Center, nu access keys.

### 4. Fă bootstrap CDK o singură dată

Din rădăcina repository-ului, pe branch-ul Etapei 1:

```bash
cd infra
npm ci
npx cdk bootstrap aws://ACCOUNT_ID/eu-central-1
```

Înlocuiește `ACCOUNT_ID` cu ID-ul contului firmei.

### 5. Creează rolul GitHub OIDC

Tot din `infra/`, cu sesiunea ta AWS:

```bash
npx cdk deploy ChameyGithubOidcStack -c env=test --require-approval never
```

Stack-ul creează:

- identity provider `token.actions.githubusercontent.com`
- rolul `chamey-github-test-deploy`

Repository-ul a fost creat după 15 iulie 2026, deci token-ul OIDC GitHub folosește subject immutable:
`repo:tksoftt80-art@373333432/Chamey@1510754084:environment:test`.
Dacă rolul a fost creat cu subject-ul vechi `repo:tksoftt80-art/Chamey:...`, redeploy `ChameyGithubOidcStack` din sesiunea owner, apoi re-rulează deploy-ul.

La final, CDK afișează `GithubTestRoleArn`. Acela este ARN-ul rolului, nu o cheie secretă. Totuși, pune-l doar în GitHub Secrets, nu în repo.

### 6. Adaugă secretul și variabilele în GitHub

În repository-ul `tksoftt80-art/Chamey`:

1. **Settings → Secrets and variables → Actions → Secrets → New repository secret**
   - Name: `AWS_TEST_ROLE_ARN`
   - Value: ARN-ul de la pasul 5
2. **Settings → Secrets and variables → Actions → Variables**
   - `AWS_BUDGET_ALERT_EMAIL` = emailul tău de owner, pentru alertele 100 / 300 / 500 USD
   - `CHAMEY_API_BASE_URL` = URL-ul API Gateway după primul deploy (opțional la primul APK; necesar ca aplicația să încarce `/v1/config`)

Nu adăuga access keys în GitHub.

### 7. Creează environment-ul GitHub `test` (recomandat)

**Settings → Environments → New environment → `test`**

Poți cere aprobare manuală înainte de deploy.

### 8. Pornește deploy-ul de test

În GitHub: **Actions → Deploy AWS test → Run workflow**

- Bifează `deploy`
- Rulează pe branch-ul Etapei 1 sau pe `main` după merge

Workflow-ul asumă rolul prin OIDC, fără chei statice, și rulează `cdk deploy ChameyTestStack` în `eu-central-1`.

### 9. Verifică health

După deploy, copiază output-ul `ApiUrl` și apelează:

```bash
curl -i "$API_URL/health"
```

Ruta publică este `GET /v1/health` pe stage-ul `v1`, deci URL-ul complet arată ca `https://xxxx.execute-api.eu-central-1.amazonaws.com/v1/health`.

### 10. Actualizează APK-ul cu URL-ul real

Setează variabila GitHub `CHAMEY_API_BASE_URL` la URL-ul API (cu `/v1/` la final) și re-rulează workflow-ul **Android APK**. Instalează noul APK pe telefon.

## Cum îmi dai acces mie, agentului

Varianta sigură:

1. Tu faci pașii 1–6.
2. Eu pot rula synth, teste și, după ce secretul OIDC există, pot cere deploy prin GitHub Actions.
3. Nu am nevoie de parolele tale AWS și nu trebuie să le văd.

Dacă vrei deploy direct din mediul agentului, folosește tot OIDC sau o sesiune temporară Identity Center, niciodată un access key pe termen lung.

## Cost

Mediul `test` pornește Aurora Serverless v2, Cognito, Lambda, API Gateway, CloudWatch și Budgets. Alertele sunt la 100 / 300 / 500 USD pe emailul din `AWS_BUDGET_ALERT_EMAIL`. Oprește stack-ul dacă nu îl folosești:

```bash
npx cdk destroy ChameyTestStack -c env=test
```
