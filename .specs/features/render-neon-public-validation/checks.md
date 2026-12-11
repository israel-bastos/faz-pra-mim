# S1 and S2 checks

## Intent

S1 prepares frontend and backend Docker images for local execution, routes
browser API calls through the same origin without changing backend product
rules, and keeps secrets out of the frontend build. S2 prepares isolated Neon
branches without importing local data. Both stages were authorized by the user
on 10/12/2026.

## Checks

1. Frontend and backend images build from their service directories using the
   versioned Dockerfiles and lockfile/pom. Proof: `docker build -t
   faz-pra-mim-frontend:s1 .` in `frontend/` and `docker build -t
   faz-pra-mim-backend:s1 .` in `backend/`.
2. Frontend listens on `0.0.0.0:$PORT` and serves `/` with HTTP 200. Backend
   listens on `0.0.0.0:$PORT` and serves `/api/genres` with HTTP 200. Proof:
   local frontend returned 200 with `PORT=3107`; backend returned 200 with
   `PORT=10000`.
3. `/api/*` proxy preserves method, query, body, cookies, CSRF and response
   cookies, passes backend status/body, and disables caching. Proof: frontend
   tests `proxies method, body, query, cookies, and CSRF headers without
   caching`, `proxies GET without a body and passes backend errors through`,
   `proxies write and metadata methods without changing their method or
   payload`, and `proxies HEAD without returning a response body`; container
   request to `/api/csrf-tokens/current` returned HTTP 200 and `Set-Cookie`.
4. Backend starts and answers `/api/genres` under a 512 MiB container memory
   limit without OOM. Proof: limited container returned HTTP 200, used about
   287 MiB at observation, and reported `OOMKilled=false`.
5. `BACKEND_URL` is server-only; database, JWT, Gemini and SMTP secrets are not
   passed to the frontend build or browser bundle. Proof: frontend Dockerfile
   declares no build arguments and `.dockerignore` excludes environment files;
   browser API requests use relative `/api` paths and no
   `NEXT_PUBLIC_API_BASE_URL` remains in frontend source/docs.

## Proof runs

- Frontend suite: `npm test` — 29 tests passed.
- Frontend checks: `npm run typecheck`, `npm run lint`, and `npm run build` —
  all exited successfully.
- Backend image: `mvn -B -ntp -DskipTests package` ran during Docker build —
  BUILD SUCCESS.
- `git diff --check` — passed; Git emitted only existing line-ending notices.

## S2 Neon checks

1. Neon project `faz-pra-mim` was reused in Free plan region `aws-sa-east-1`
   (São Paulo). The CLI branch listing reported `production` and `qa` as ready.
2. JDBC inspection of each branch reported `DATABASE=production`.
3. Both branches reported Flyway version `8` and eight history rows.
   Spring Boot started against QA, initialized JPA, then shut down gracefully;
   Maven reported `BUILD SUCCESS`. Production migrations V7 and V8 were applied
   through Flyway before the same schema inspection.
4. JDBC row counts showed zero rows in every non-genre product table, including
   account profiles, local credentials, email/refresh sessions, songs, and
   repertoire tables. `flyway_schema_history` was preserved with eight rows.
5. `tb_genres` contains exactly six rows: `MPB`, `Pagode`, `Pop Rock`, `Rock`,
   `Samba`, and `Sertanejo`.
6. Neon credentials were used only in the process environment for the runtime
   and JDBC inspection; no connection string or secret was written to the repo
   or included in output.

## S2 proof runs

- `neon branches list --project-id ... --output json` — both expected branches
  reported `ready`.
- A temporary JDBC inspector queried the schema, Flyway version, genre names,
  and per-table row counts on both branches. It printed no personal data or
  connection credentials.
- Spring Boot started against QA in servlet mode and shut down cleanly. The
  V8 schema and genre-only data state were independently confirmed on both
  branches after startup.
- No automated tests were run for S2; no application code changed in this
  stage.
- Independent read-only review found no material contradictions in the S2
  implementation record.

## User settlements during S2

- “Mantenha SP então.” — keep the existing Neon project in São Paulo.
- “A única coisa que não abro mão é que não tenha nenhum dado lá a não ser os gêneros das músicas, qualquer outra coisa tem que ser deletada.” — remove all other product data.
- “Não precisa remover MPB, pode deixar também totalizando 6.” — retain MPB, for six genres total.

## User settlement after S2: AD-024

- “vamos usar bancos locais com dados ficticios” — development branches use local Postgres; the current `.env` target was checked as `localhost:5432/fazpramim`, but fake-data fixtures have not been created.
- “a de QA tem que ser uma cópida D-1 de production” and “QA seja uma base saudável ... acesso a dados reais” — QA uses a production-derived D-1 snapshot; current Neon branches still contain only the six genres.

No Neon data was changed after S2 to implement this operating decision. Snapshot cadence/automation, access control, retention, and treatment of personal data, credentials, sessions, and tokens remain to be designed before enabling copies.

## Handoff

S2 is complete. Neon has the prepared `production` and `qa` branches in São
Paulo, each with the `production` database and verified V8 genre-only product
data. S3–S7 are still unimplemented and require their own authorization; they
cover Render QA, GitHub Actions checks/deploys, public Render services, hosted
journey validation, and cost/operations review.

## Limits

No Render services, GitHub Actions workflows, or remote secrets were configured;
S3–S7 remain pending separate authorization. The Docker install reported one
critical npm audit finding in S1; its package and production impact were not
investigated.
## S3 QA checks

**Settled mid-build:** Em 11/12/2026, o usuário confirmou usar o Neon
`qa` atual para validar a S3 e definir o snapshot D-1 em etapa separada.

1. The two QA services use the repository Dockerfiles, Virginia, Free,
   disabled auto-deploy and separate QA URLs. Verify in the Render service
   settings.
2. A push to a single-level `feature-*-test` branch triggers both QA hooks with
   the exact push SHA. The workflow fails on missing secrets, hook errors or
   a deploy that does not reach live. Verify with a GitHub Actions run and the
   two matching Render deploy records.
3. One workflow at a time owns the QA deploy slot and publishes the verified
   commit SHA in its summary. Verify the concurrency group and the summary.
4. The QA backend uses the Neon `qa` branch and the QA frontend uses the QA
   backend URL. Verify service configuration and HTTPS smoke requests to
   `/`, `/api/genres` and `/api/csrf-tokens/current` through the frontend.

## S6 checks

| Check | Critério | Evidência |
| --- | --- | --- |
| S6.26 | Inclusão, TXT, busca, associação, roteiro e impressão funcionam sem persistir a biblioteca ou o roteiro. | Fumaça Chromium na URL pública. Verificação de PDF e estado vazio após recarregar. |
| S6.27 | Após ociosidade, a página e o catálogo respondem em até 120 s no mesmo fluxo. | Medição por HTTPS. O catálogo pelo proxy excedeu o limite tanto em QA como em produção. |
| S6.28 | A fila retoma após 503 e o backend espaça consultas por pelo menos 1,2 s. Verificar eventos de suspensão. | Fumaça Chromium com 503 simulado, busca e lookup reais na URL pública, `MusicBrainzRestClientTest` e consulta de eventos Render. |
| S6.29 | O Gemini permanece indisponível sem configuração gratuita confirmada e sem limites definidos. Antes de enviar, o backend limita a três tentativas diárias por navegador, aplica o teto global e valida o tamanho. Um 503 não provoca nova tentativa. | `GuestSuggestionServiceTest`, `GuestSuggestionSecurityTest`, `GeminiGuestClientConfigurationTest` e prova concorrente da V9 no PostgreSQL 17 descartável. |
| S6.30 | Contas que exigem email ficam fora da jornada anônima. | Navegação pública pelo Chromium e `/api/songs` com 401 sem sessão. |
| S6.31 | Fumaça cobre 360, 390 e 1280 px, CSRF, catálogo, TXT, busca, falha de provedor e PDF, sem gravações remotas. | Navegador na URL pública e em QA. MusicBrainz simulado no teste de QA. Snapshot D-1 pendente. |

**Dispatched:** Verifier para a S6 no diff do workspace em relação ao HEAD.
