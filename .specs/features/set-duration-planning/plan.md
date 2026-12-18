# Duração configurável por set

**Approved**: 2026-12-18 - user: "Plano aprovado."

> Build this with **tlc-implement**. Every criterion becomes a check with a
> proof; no open question is settled while building.

## Problem

O planejador recebe uma duração total fixa de 1, 2 ou 3 horas e uma quantidade
separada de 1 a 3 sets. A duração representa tempo tocado, sem intervalos. A IA
confere a duração conhecida da biblioteca contra esse total e pode retornar um
roteiro abaixo ou acima da meta. Essa configuração não permite dizer quanto cada
set deve durar e dificulta perceber se a biblioteca cobre o tamanho planejado.

Quando esta mudança estiver disponível, a banda poderá definir de 1 a 3 sets,
informar duração e quantidade-alvo de músicas em cada set, ver o total estimado
pela soma das durações dos sets e receber aviso antes da geração por IA quando a
biblioteca não tiver duração conhecida suficiente. A sugestão da IA ultrapassará
a duração-alvo de cada set.

## Shape

Este plano reutiliza os módulos `repertoire` e `library`, os rascunhos manual e
de IA existentes, o catálogo central pt-BR e a porta atual `SuggestionProvider`.
As regras de soma, capacidade, validação por set e persistência ficam nos
serviços de `repertoire` cobertos por testes; o backend continua dono das regras
para os fluxos autenticado e anônimo.

1. A pessoa configura 1 a 3 sets no frontend; cada configuração contém duração
   em minutos e quantidade-alvo de músicas. O frontend mostra o total como a
   soma das durações configuradas.
2. `/library` salva o rascunho manual e o de IA em `repertoire` (exists); o
   serviço valida os sets e persiste configuração, seleção, ordem e momentos.
3. A geração autenticada entra em `repertoire` (exists); o serviço consulta a
   biblioteca por `LibrarySongQuery` (exists), compara a soma das durações
   conhecidas com o total configurado e, se houver capacidade, chama
   `SuggestionProvider` (exists). O serviço valida cada set antes de salvar a
   sugestão no rascunho de IA.
4. A jornada pública mantém a mesma configuração em memória no frontend (exists)
   e envia duração, quantidade-alvo e músicas ao endpoint anônimo de
   `repertoire` (exists). O backend aplica os mesmos cálculos e validações e
   retorna a sugestão sem persistência.
5. Ao salvar um repertório manual ou de IA, `repertoire` (exists) copia as
   configurações dos sets para o repertório salvo e para sua ocorrência
   imutável. Leituras, tela de repertórios salvos e impressão mostram o total
   calculado pela soma dessas configurações.
6. Antes da entrada desta versão nos ambientes local, QA e produção, os bancos
   serão recriados pelas migrations Flyway, removendo os dados existentes
   conforme AD-028. O schema e os dados de catálogo serão recriados a partir das
   migrations vigentes.

```mermaid
sequenceDiagram
    actor A as Artista ou visitante
    participant F as Frontend
    participant R as Repertoire Spring
    participant L as Library Spring
    participant P as SuggestionProvider
    participant D as PostgreSQL
    A->>F: 1. Define sets, durações e metas de músicas
    F->>R: 2. Salva rascunho manual ou de IA
    R->>D: 2. Persiste configuração e seleção
    A->>F: 3. Solicita sugestão de IA
    F->>R: 3/4. Envia configuração e biblioteca (visitante) ou usa rascunho (conta)
    R->>L: 3. Consulta músicas e durações conhecidas (conta)
    L-->>R: 3. Dados da biblioteca
    R->>P: 3/4. Solicita sugestão quando a biblioteca cobre o total
    P-->>R: 3/4. Músicas, momentos e sets
    R-->>F: 3/4. Sugestão validada ou erro de capacidade
    A->>F: 5. Salva repertório
    F->>R: 5. Cria repertório e ocorrência
    R->>D: 5. Persiste cópias imutáveis das configurações
```

**Changes underneath**

| Front | What changes |
| --- | --- |
| domain | `durationMinutes` atualmente representa uma meta total de 60, 120 ou 180 minutos; passa a representar a meta de um set individual, entre 1 e 120 minutos. `setCount` passa a corresponder a 1–3 configurações explícitas de set. |
| AI rules | A capacidade da biblioteca e a duração selecionada são validadas por soma total e por set, usando somente durações conhecidas; uma sugestão válida precisa ultrapassar a meta de cada set. |
| stored data | Os rascunhos manual e de IA, repertórios salvos e ocorrências passam a guardar as configurações de cada set. Não há backfill: AD-028 autoriza recriar todos os bancos local, QA e produção pelas migrations. |
| readers | `/`, `/library`, carregamento de rascunhos, repertórios salvos, ocorrências, resumo e impressão passam a ler os dados por set e o total derivado. |
| contracts | Requisições e respostas atuais de planejamento passam a usar a lista `sets`; os clientes web e a API são atualizados juntos nos caminhos existentes, sem criar uma nova versão de API. |

```mermaid
erDiagram
    ACCOUNT ||--o| MANUAL_DRAFT : owns
    ACCOUNT ||--o| AI_DRAFT : owns
    MANUAL_DRAFT ||--|{ MANUAL_DRAFT_SET : configures
    AI_DRAFT ||--|{ AI_DRAFT_SET : configures
    MANUAL_DRAFT_SET ||--o{ MANUAL_DRAFT_SONG : contains
    AI_DRAFT_SET ||--o{ AI_DRAFT_SONG : contains
    ACCOUNT ||--o{ SAVED_REPERTOIRE : owns
    SAVED_REPERTOIRE ||--|{ SAVED_REPERTOIRE_SET : configures
    SAVED_REPERTOIRE ||--|{ SAVED_REPERTOIRE_SONG : contains
    SAVED_REPERTOIRE ||--|| REPERTOIRE_OCCURRENCE : records
    REPERTOIRE_OCCURRENCE ||--|{ OCCURRENCE_SET : copies
    REPERTOIRE_OCCURRENCE ||--|{ OCCURRENCE_SONG : copies
```

New: uma configuração por set para rascunho manual, rascunho de IA, repertório
salvo e ocorrência. Cada configuração guarda número do set, duração-alvo em
minutos e quantidade-alvo de músicas. `totalDurationMinutes` é derivado pela
soma das durações dos sets e não é fonte independente. A jornada anônima não
grava configurações no banco. One-way constraints: cada pai autenticado tem de
1 a 3 configurações ordenadas; duração de set entre 1 e 120 minutos; a
quantidade-alvo de músicas é um inteiro positivo; ocorrências copiam a
configuração do momento do salvamento (door 1). Os bancos local, QA e produção
são reinicializados por AD-028 (door 2).

```mermaid
stateDiagram-v2
    [*] --> Configurando: define 1–3 sets
    Configurando --> RascunhoManual: adiciona ou organiza músicas
    Configurando --> SolicitandoIA: pede sugestão
    SolicitandoIA --> RascunhoIA: sugestão validada
    SolicitandoIA --> Configurando: biblioteca insuficiente ou erro
    RascunhoManual --> Salvo: salva repertório
    RascunhoIA --> Salvo: salva repertório
    Salvo --> OcorrenciaImutavel: registra músicas e configuração
```

## Surface

| Route | In | Out | Status | Who |
| --- | --- | --- | --- | --- |
| `GET /api/repertoires/current` (contract changes) | none | rascunho manual com `sets` e `totalDurationMinutes` | `200`, unauthenticated `401` | conta autenticada |
| `PUT /api/repertoires/current` (contract changes) | `sets` (1–3 itens), seleção manual, gênero, notas e intenção | rascunho manual atualizado com `sets` e total derivado | `200`, input inválido `400`, unauthenticated `401`, CSRF `403` | conta autenticada |
| `POST /api/repertoires` (response changes) | título obrigatório do contrato atual | repertório salvo com configurações dos sets e total derivado | `201`, rascunho inválido `400`, unauthenticated `401`, CSRF `403` | conta autenticada |
| `GET /api/repertoires`, `GET /api/repertoires/{id}` (response changes) | none / ID | repertórios salvos com configurações e total derivado | `200`, missing/foreign `404`, unauthenticated `401` | conta autenticada |
| `PUT /api/repertoires/{id}` (response changes) | campos de edição atuais | repertório salvo com configurações preservadas e total derivado | `200`, input inválido `400`, missing/foreign `404`, unauthenticated `401`, CSRF `403` | conta autenticada |
| `GET /api/ai-repertoire-drafts/current` (contract changes) | none | rascunho IA com `sets` e total derivado | `200`, unauthenticated `401` | conta autenticada |
| `PUT /api/ai-repertoire-drafts/current` (contract changes) | `sets`, seleção, momentos e parâmetros IA atuais | rascunho IA atualizado com `sets` e total derivado | `200`, input inválido `400`, unauthenticated `401`, CSRF `403` | conta autenticada |
| `POST /api/ai-repertoire-drafts` (input/response changes) | configuração atual do rascunho IA | sugestão validada com `sets` e músicas | `200`, biblioteca insuficiente `400`, IA indisponível `503`, resposta inválida/curta `502`, unauthenticated `401` | conta autenticada |
| `POST /api/ai-repertoire-drafts/snapshots` (response changes) | título obrigatório do contrato atual | repertório e ocorrência com configurações por set | `201`, rascunho inválido `400`, unauthenticated `401`, CSRF `403` | conta autenticada |
| `GET /api/repertoire-occurrences` (response changes) | none | ocorrências imutáveis com configurações dos sets e total derivado | `200`, unauthenticated `401` | conta autenticada |
| `POST /api/repertoire-suggestions` (contract changes) | `sets`, músicas e parâmetros públicos atuais | sugestão transitória com `sets` e músicas | `200`, entrada/capacidade inválida `400`, cota `429`, IA indisponível `503`, resposta inválida/curta `502`, CSRF inválido/ausente `403` | qualquer visitante com os cookies/CSRF atuais |

Todas as alterações mantêm autenticação e CSRF atuais. Erros de capacidade
continuam usando `LIBRARY_DURATION_INSUFFICIENT`; as mensagens pt-BR ficam no
catálogo central. Nenhum endpoint novo ou integração externa é consumido.

## Landing

| One-way door | Literal shape | Alternative rejected |
| --- | --- | --- |
| Contrato de configuração de sets | `sets: [{setNumber, durationMinutes, targetSongCount}]`; `sets` contém 1–3 itens, `durationMinutes` aceita inteiro de 1 a 120 e `targetSongCount` é inteiro positivo. Respostas incluem `totalDurationMinutes`, sempre derivado da soma. Aplicar aos endpoints autenticados e anônimos já existentes. | Manter `durationMinutes` global e `setCount` separado não representa durações individuais nem define a quantidade-alvo por set. |
| Dados persistidos por set | Filhos ordenados por `setNumber` nos rascunhos manual/IA, repertórios salvos e ocorrências. Cada filho guarda a meta de duração e de quantidade de músicas. `totalDurationMinutes` não é duplicado como valor gravado. | Um campo global não distingue as durações; JSONB manteria validações de ordem, cardinalidade e limites somente na camada da aplicação, em vez das constraints relacionais alinhadas às convenções JPA atuais. |
| Critério de capacidade e validade da IA | Durações desconhecidas contam como zero. Antes da chamada, a soma conhecida da biblioteca deve ser estritamente maior que a soma das metas dos sets. A soma conhecida das músicas escolhidas em cada set também deve ser estritamente maior que sua meta. Não limitar o excedente; instruir a IA a buscar o menor excedente possível. | Aceitar igualdade ou duração inferior contradiz a ordem do usuário de superar a meta e nunca encurtar o show. |
| Reset dos ambientes | Recriar os bancos local, QA e produção a partir das migrations Flyway; remover contas, credenciais, sessões, músicas, repertórios, ocorrências e contadores existentes. Preservar arquivos de migrations versionadas e segredos/configuração fora do banco. Autorização do usuário: “Pode apagar o banco todo e começamos novamente com a nova regra.” Escopo confirmado: “Local, QA e produção”. | Backfill, duração igual por set ou retenção parcial de registros antigos manteria dados cujo valor por set nunca foi informado e contrariaria a autorização de recomeçar com o banco limpo. |

- Nada além destas portas é difícil de reverter.

## Criteria

### S1: Configurar e salvar a duração de cada set (P1)

Uma pessoa configura sets, vê o total derivado e conserva rascunhos e
repertórios com suas configurações completas.

**Acceptance Criteria**

1. WHEN a pessoa escolhe 1, 2 ou 3 sets THEN o sistema SHALL apresentar exatamente esse número de configurações, numeradas em ordem de execução.
2. WHEN a pessoa informa a duração de um set THEN o sistema SHALL aceitar somente minutos inteiros entre 1 e 120, inclusive; 1, 30, 80 e 120 são válidos, enquanto 0, 121 e valores fracionários são inválidos.
3. WHEN a pessoa informa a quantidade-alvo de músicas de um set THEN o sistema SHALL aceitar um inteiro positivo; a quantidade será tratada como meta flexível da IA, não como máximo de faixas.
4. WHEN os sets têm durações de 60, 30 e 90 minutos THEN o sistema SHALL exibir `totalDurationMinutes` igual a 180, equivalente a 3h.
5. The displayed total SHALL represent only the sum of configured set durations; it SHALL include no interval, arrival, setup, or venue-stay time.
6. WHEN a pessoa altera a configuração de um rascunho manual ou de IA THEN o sistema SHALL salvar automaticamente essa configuração independentemente no respectivo rascunho e restaurá-la após recarregar `/library`.
7. WHEN the set count changes THEN the system SHALL preserve existing song selections and order, applying the current compatible-set and stage rules to any selection whose set is removed.
8. WHEN a manual or AI repertoire is saved THEN the system SHALL store each set's configured duration and target song count in the saved repertoire and its immutable occurrence.
9. WHEN a saved repertoire is edited under existing edit rules THEN the system SHALL preserve set configurations and its original occurrence; the computed total SHALL remain the sum of the saved set durations.
10. WHEN a person views, prints, or opens a saved-repertoire summary THEN the system SHALL show the computed total and the duration for each set from its saved configuration.
11. WHEN a public visitor changes set configurations THEN the frontend SHALL retain them only in the current page session, consistent with the existing anonymous-workspace rule.
12. WHEN the API receives `sets` THEN it SHALL require 1–3 sequential items, unique `setNumber` values from 1 through the item count, each `durationMinutes` from 1 through 120, and positive `targetSongCount`; invalid input SHALL return HTTP 400.

### S2: Check library capacity and generate sets that exceed their targets (P1)

AI suggestions use known durations and per-set targets, and fail before replacing a prior draft when the library or provider response is insufficient.

**Acceptance Criteria**

1. WHEN a person requests a suggestion THEN the backend SHALL sum only non-null library `durationSeconds` and compare that sum with the sum of all configured set durations.
2. IF known library duration is less than or equal to the configured total THEN the backend SHALL return `LIBRARY_DURATION_INSUFFICIENT`, show a pt-BR message with available known duration and required total, and make no provider call; 120 known minutes against 180 required minutes SHALL return HTTP 400.
3. WHEN the backend calls the provider THEN the request SHALL include every set's duration and target song count, and every library song's ID, title, artist, and known duration in seconds or `null`.
4. WHEN the backend asks the provider to compose the sets THEN the request SHALL instruct it to use only library songs, use no song more than once, target each set duration while exceeding it, seek the smallest practical excess, and treat song counts as flexible targets that may be exceeded to avoid a short set.
5. WHEN validating a provider response THEN each configured set SHALL contain at least one song, all songs SHALL belong to the submitted/library set and be unique across the show, moments SHALL remain compatible with their set, and set order SHALL be nondecreasing.
6. IF the sum of known song durations in any returned set is less than or equal to that set's configured duration THEN the backend SHALL reject the response with `AI_SUGGESTION_DURATION_INSUFFICIENT` and SHALL preserve the previous AI draft.
7. WHEN selected songs have unknown durations THEN the backend SHALL count each as zero for the strict per-set duration check and SHALL not invent or infer a duration.
8. IF a provider response omits a set, uses an external or repeated song, or has an invalid moment/order THEN the backend SHALL reject it and preserve the previous AI draft.
9. WHEN the user requests the same configuration through the authenticated or anonymous planner THEN both paths SHALL apply the same capacity, per-set duration, uniqueness, and stage-compatibility rules.
10. WHEN a manual draft is shorter than a configured set target THEN the system SHALL allow the user to continue editing or save according to the existing manual flow; the pre-generation capacity gate SHALL apply only to AI suggestions.

## Out of scope

| Excluded | Why |
| --- | --- |
| Configuring or estimating interval duration, event arrival/setup time, or time spent at the venue | The user explicitly defined total show duration as the sum of set durations and excluded those periods. |
| Automatically choosing songs for manual planning or blocking a manual repertoire that is below target | Manual selection remains user-controlled; the capacity gate is for AI generation. |
| Changing song durations, external metadata rules, genre catalog, stage taxonomy, or AI provider | These rules remain as documented and are independent of the set-duration change. |
| Keeping or converting existing production data | The user authorized full data reset in local, QA, and production. |
| New infrastructure, asynchronous jobs, paid plans, metrics changes, or third-party API version | No new integration or architecture is required for this scope. |

## Assumptions

| Assumption | Chosen default | Rationale | Confirmed? |
| --- | --- | --- | --- |
| Unit and limits for set duration | Whole minutes from 1 through 120 inclusive | User chose whole minutes with no fixed increments and confirmed a maximum of 2h per set. | y |
| Set count | 1–3; number of configured set entries determines count | User kept the existing 1–3 set choice and requires an individual duration for each. | y |
| Target song count | Positive whole-number target per set; IA may exceed it when needed to exceed duration | User confirmed flexible target per set and that duration takes priority. | y |
| Initial target in the form | 15 songs per set, editable immediately | Interface convenience only; it is a flexible target and does not constrain generation. | n |
| Unknown song durations | Count as zero for capacity and suggestion validation | The existing product rule already excludes unknown durations from capacity; user confirmed all other listed rules were clear. | y |
| Legacy database records | Reset all product data in local, QA, and production before this version; do not backfill | User explicitly authorized a full reset and selected all three environments. | y |
| Displayed total | Sum of configured set durations, regardless of the final selected-song duration sum | User defined show estimate from the set durations and excluded interval/event time. | y |

**Open questions:** none - all resolved or logged above.

## Differences from the source

| Source shows | Product shows | Confirmed |
| --- | --- | --- |
| `docs/produto.md` and `docs/decisoes.md`: one show-duration choice of 1, 2, or 3 hours, separate from a 1–3 set count | Per-set durations of 1–120 whole minutes; the show estimate is their sum, with no interval or event-time addition | y - AD-028 |
| Current AI rule permits a selection to meet or exceed the overall duration and defines the selected duration as a minimum without an upper bound | Known library duration must exceed the summed target; every generated set must exceed its own target, seeking the smallest practical excess; short suggestions are rejected | y - AD-028 |
| Existing data stores one total duration and set count | Local, QA, and production databases are reset and recreated from Flyway migrations; legacy totals are not converted into invented set durations | y - AD-028 |

## Sources

- `docs/produto.md` - binding - current library, manual/AI planning, history and duration rules; superseded portions are listed above.
- `docs/decisoes.md` - binding - current duration/capacity decisions and AD-028.
- User-confirmed conversation on 2026-12-18 - binding - 1–3 sets, each configured from 1–120 whole minutes, flexible song-count targets, strict exceedance, known-duration capacity gate, total as sum of sets, no interval/event duration, and complete reset of local, QA, and production data.
