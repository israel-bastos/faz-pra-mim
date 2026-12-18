# Duração configurável por set checks

Build: `npm --prefix frontend run typecheck`; `npm --prefix frontend run lint`; `npm --prefix frontend run build`; `powershell.exe -NoProfile -Command "& 'C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd' -B -ntp -f backend/pom.xml verify"`
Run frontend: `npm --prefix frontend test -- --test-reporter=spec`
Run backend: `powershell.exe -NoProfile -Command "& 'C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd' -B -ntp -f backend/pom.xml test"`
Plan: `.specs/features/set-duration-planning/plan.md`

10 checks in 2 slices · 4 one-way doors · 0 open

## Checks

### S1 - Configurar e salvar a duração de cada set

**C1** - A configuração aceita 1–3 sets ordenados e durações inteiras de 1–120 min, rejeitando 0, 121 e valores fracionários (AC 1, 2, 12)
Proof: run backend | PlannerOptionsTest
Proof: run frontend | set-duration-rules.test.ts

**C2** - A quantidade-alvo é positiva por set, o total é a soma (60+30+90=180) e as metas e seleções permanecem independentes entre rascunhos (AC 3, 4, 6)
Proof: run backend | PlannerOptionsTest
Proof: run backend | PlannerServiceTest
Proof: run frontend | set-duration-rules.test.ts

**C3** - Alterar a quantidade de sets preserva seleção e ordem; salvar, reabrir, imprimir e resumir repertórios mantém duração/meta de cada set e ocorrência original (AC 7–10)
Proof: run backend | SavedRepertoireServiceTest
Proof: run frontend | set-duration-rules.test.ts

**C4** - A jornada anônima mantém configurações somente na sessão da página e a API rejeita entradas de set inválidas com HTTP 400 (AC 11, 12)
Proof: run backend | GuestSuggestionServiceTest
Proof: run frontend | set-duration-rules.test.ts

### S2 - Conferir capacidade e gerar sets acima das metas

**C5** - Durações `null` contam como zero; capacidade conhecida igual ou menor que o total configurado retorna `LIBRARY_DURATION_INSUFFICIENT` antes de chamar a IA (AC 1, 2, 7)
Proof: run backend | PlannerDurationPolicyTest
Proof: run backend | GuestSuggestionServiceTest

**C6** - O prompt contém duração e quantidade-alvo de cada set, durações conhecidas/null da biblioteca, uso exclusivo de músicas da biblioteca e instruções de exceder cada meta pelo menor valor prático (AC 3, 4)
Proof: run backend | AiPlannerServiceTest

**C7** - A resposta só é aceita quando cobre todos os sets, usa músicas únicas da biblioteca, mantém ordem e momentos válidos, e cada set soma duração conhecida estritamente maior que sua meta (AC 5–9)
Proof: run backend | PlannerDurationPolicyTest
Proof: run backend | GuestSuggestionServiceTest

**C8** - Uma resposta curta ou inválida retorna erro de provedor e preserva o rascunho IA anterior; uma seleção manual abaixo da meta continua editável e salvável (AC 6, 8, 10)
Proof: run backend | AiPlannerServiceTest
Proof: run frontend | set-duration-rules.test.ts

**C9** - A implantação recria os bancos local, QA e produção pelas migrations e não mantém contas, músicas, repertórios, ocorrências ou contadores antigos (Landing door 4)
Proof: walk - confirmar bancos limpos e schema Flyway recriado em cada ambiente antes de liberar a versão

**C10** - Os endpoints mantêm os status HTTP previstos, autenticação por conta, CSRF nas mutações, cota pública e códigos de falha do provedor (Surface)
Proof: run backend | PlannerServiceTest
Proof: run backend | GuestSuggestionSecurityTest

## Coverage

| Set (size) | Member -> proof | Unproven |
| --- | --- | --- |
| Landing door: REST contract shape (1) | `sets` + derived `totalDurationMinutes` C1–C4 | - |
| Landing door: relational set data (1) | draft/saved/occurrence associations C2–C3 | - |
| Landing door: strict AI duration rule (1) | capacity and each generated set exceed target C5, C7 | - |
| Landing door: complete environment reset (1) | local, QA, production fresh Flyway schemas C9 | - |
| set-count inputs (3) | 1 set C1 · 2 sets C1 · 3 sets C1 | - |
| duration boundaries (6) | 1 C1 · 30 C1 · 80 C1 · 120 C1 · 0 C1 · 121/fraction C1 | - |
| `GET /api/repertoires/current` statuses (2) | 200 C2 · 401 C10 | - |
| `PUT /api/repertoires/current` statuses (4) | 200 C2 · 400 C1 · 401 C10 · 403 C10 | - |
| `POST /api/repertoires` statuses (4) | 201 C3 · 400 C3 · 401 C10 · 403 C10 | - |
| `GET /api/repertoires`, `GET /api/repertoires/{id}` statuses (3) | 200 C3 · 404 C3 · 401 C10 | - |
| `PUT /api/repertoires/{id}` statuses (5) | 200 C3 · 400 C3 · 404 C3 · 401 C10 · 403 C10 | - |
| `GET /api/ai-repertoire-drafts/current` statuses (2) | 200 C2 · 401 C10 | - |
| `PUT /api/ai-repertoire-drafts/current` statuses (4) | 200 C2 · 400 C1 · 401 C10 · 403 C10 | - |
| `POST /api/ai-repertoire-drafts` statuses (5) | 200 C7 · 400 C5 · 503 C10 · 502 C7 · 401 C10 | - |
| `POST /api/ai-repertoire-drafts/snapshots` statuses (4) | 201 C3 · 400 C3 · 401 C10 · 403 C10 | - |
| `GET /api/repertoire-occurrences` statuses (2) | 200 C3 · 401 C10 | - |
| `POST /api/repertoire-suggestions` statuses (6) | 200 C7 · 400 C1/C5 · 429 C10 · 503 C10 · 502 C7 · 403 C10 | - |
| known-duration capacity (3) | below C5 · equal C5 · above C7 | - |
| returned-set duration (3) | below C7 · equal C7 · above C7 | - |
| song duration absence (1) | `null` counts zero C5/C7 | - |
| saved lifecycle (3) | save C3 · edit preserves sets C3 · occurrence remains original C3 | - |
| manual selection below target (1) | remains editable/savable C8 | - |
| environment reset (3) | local C9 · QA C9 · production C9 | - |

## Swept

- validation: C1, C4
- failure modes: C5, C8
- idempotency: existing - draft PUT replaces its own account-scoped state; snapshot creation keeps existing non-idempotent POST semantics
- authorization: C10 - account endpoints require authenticated account scope; guest suggestion uses existing CSRF and quota guards
- concurrency: existing - draft updates use current synchronous transaction behavior; no concurrent processing added
- data lifecycle: C3, C9
- dependency failure: C8
- state transitions: C5, C8
- observability: n/a - no logging or metrics requested

## Handoff

- **Settled mid-build:** backend and frontend use `sets` plus a derived `totalDurationMinutes`; legacy Java helper constructors are internal only and ignored by JSON serialization.
- **Dispatched:** none
- **Boundary:** local feature code and migrations are implemented for the active authenticated `/library` flow and both suggestion APIs; full backend suite (104 tests), frontend lint, typecheck, focused rule tests, production build and automated gate pass. The independent read-only review found no concrete code defect. The anonymous homepage remains inactive during the local account pilot, so its UI integration is partial. The all-environment reset, Flyway application to a database and release remain pending. Maven runs through the installed IntelliJ Maven command in PowerShell.
- **Abandoned:** none
- **Walked:** C1, C2, C5, C6, C7, C8, C10 locally; C3 and C4 partial; C9 pending until the three databases are explicitly reset and Flyway schemas are verified.
