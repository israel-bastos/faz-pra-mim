# S1 verification

**Reviewer**: independent verifier agent
**Result**: no remaining blockers.

The proxy preserves method, query, body, cookies, CSRF, response status/body and
`Set-Cookie`; the request and response disable caching. Review confirmed that
frontend and backend use runtime `PORT`, the chosen health paths are valid, and
the frontend image receives only server-side `BACKEND_URL`. The backend
returned HTTP 200 under a 512 MiB limit without OOM.

The reviewer initially noted missing tests for PATCH, DELETE, HEAD and OPTIONS.
Added tests covering PUT/PATCH/DELETE/OPTIONS method/body passthrough and HEAD
body suppression. The verifier confirmed this closes the gap; `npm test` then
passed all 29 tests.

No commit was created because the shared worktree already contains unrelated
uncommitted project changes; this implementation is limited to the S1 files.

## S6 verification

**Verdict**: FAIL
**Proofs**: relatório de retomada, script Chromium temporário e Surefire. Sem `proofs.md` para a S6. Revisão do workspace sobre `fcb4a78`.
**Verifier**: subagente independente.

### Checks

| Check | Test | Holds |
| --- | --- | --- |
| S6.26 | `playwright-test-s6-public.js` e `docs/retomada.md` | Sim. O script verifica inclusão, importação, busca, associação simulada, conteúdo da folha, geração de PDF e descarte ao recarregar. A busca e o lookup reais estão registrados na retomada. |
| S6.27 | Medição HTTPS de QA em `docs/retomada.md` | Não. A página abriu em 12,3 s e o catálogo pelo proxy ultrapassou 120 s no mesmo fluxo. O tempo direto do backend e o tempo do proxy aquecido medem caminhos diferentes. A medição pública estava pendente no momento da revisão. |
| S6.28 | `MusicBrainzRestClientTest`, Chromium e consulta de eventos Render registrada na retomada | Sim, para a amostra. O cliente serializa chamadas e aplica 1,2 s em código. O teste de tempo tolera 1,1 s e portanto aceitaria uma regressão de até 100 ms. O script verifica recuperação após 503 simulado. A consulta de eventos não encontrou suspensão. |
| S6.29 | `GuestSuggestionServiceTest`, `GuestSuggestionSecurityTest`, `GeminiGuestClientConfigurationTest` e `S6PostgresProbeTest` | Parcial. O bloqueio por padrão, reserva antes do envio, teto global e três vagas por UUID fixo têm evidência. A identidade de navegador pode mudar entre pedidos concorrentes. A prova de retentativa verifica as duas camadas isoladas. A cota e o projeto gratuito reais seguem pendentes. |
| S6.30 | `playwright-test-s6-public.js` e `docs/retomada.md` | Sim. A fumaça segue o fluxo anônimo, verifica HTTP 401 em `/api/songs` e não percorre uma operação que exija email. |
| S6.31 | `playwright-test-s6-public.js` e `docs/retomada.md` | Sim, com a base de QA disponível. O script percorre catálogo, CSRF, API, TXT, busca, falha simulada e PDF. A verificação responsiva mede ausência de rolagem horizontal no roteiro em três larguras. A retomada registra ausência de gravações remotas e snapshot D-1 pendente. |

### Findings

| Finding | Evidence | Fix | Closed |
| --- | --- | --- | --- |
| Recuperação de QA acima de 120 s, com medição pública pendente durante a revisão | Resultado HTTPS na retomada | Concluir a medição pública após 15 minutos de ociosidade e aplicar o bloqueio de publicação previsto se exceder o limite | |
| Três tentativas são garantidas por UUID apresentado, com lacuna na identidade do navegador | `GuestSuggestionController` gera UUID por pedido sem cookie e aceita qualquer UUID válido. Um navegador que envie quatro pedidos antes de receber o primeiro cookie pode obter quatro contadores. A prova PostgreSQL usa um UUID fixo e o teste MVC verifica apenas `HttpOnly`. | Confirmar identidade estabelecida antes de reservar e testar reutilização, primeira solicitação concorrente e cookie inválido. Manter a IA desligada até revisar os limites e o projeto gratuito. | |
| A prova de 503 não inspeciona a integração usada pelo endpoint | `GeminiGuestClientConfigurationTest` chama `Client.models.generateContent` e invoca `RetryTemplate` separadamente. Um modelo configurado com outra instância poderia passar. O teste de serviço confirma que o valor do limite chega ao adaptador simulado. | Exercitar a chamada pelo `GeminiSuggestionProvider` e pelo `ChatModel` configurado, com provedor local, verificar uma chamada e o limite de saída no corpo recebido. | |

Exemplos avaliados por leitura do código. Quatro pedidos iniciais concorrentes, cada um antes do primeiro `Set-Cookie`, usam UUIDs distintos enquanto houver teto global. Uma primeira chamada depois da meia-noite do Pacífico usa nova chave diária mesmo com o cookie anterior. Não executei chamadas à URL pública durante a janela de ociosidade, nem repeti os testes locais. O relatório Surefire da prova PostgreSQL registra uma aprovação e o teste temporário correspondente não está no diff revisado.
