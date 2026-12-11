# Next.js e primeiro lançamento gratuito sem conta

**Approved**: 2026-12-10 - user: "Vamos implementar então. Pode começar."

> Build this with **tlc-implement**. Every criterion becomes a check with a
> proof; no open question is settled while building.

## Problem

O frontend atual é uma aplicação web implementada com Expo Router e componentes
React Native. A entrada exige login; conta, biblioteca, rascunhos, repertórios
salvos e métricas dependem de estado persistido no backend. A primeira versão
pública precisa permitir que qualquer pessoa prepare músicas e um roteiro sem
criar conta, enquanto o produto também precisa migrar para Next.js antes da
hospedagem AWS.

Quando este plano estiver concluído, uma pessoa poderá abrir o Faz Pra Mim,
montar uma biblioteca temporária, pesquisar metadados no MusicBrainz, planejar
um roteiro manualmente ou receber uma sugestão da IA, e imprimir o resultado em
PDF. Recarregar ou fechar a página encerrará a sessão. O Spring Boot continuará
sendo o único backend de regras, autenticação e integrações.

## Shape

O plano reaproveita o catálogo pt-BR, as regras atuais de repertório, a porta de
provedor de IA e o adaptador MusicBrainz; os fluxos de conta são migrados e
preservados para uso futuro, mas não aparecem na navegação gratuita. Regras de
entrada, duração, compatibilidade de set e validação das respostas da IA ficam
em módulos alcançados por testes; a sessão anônima permanece somente na memória
da página, sem localStorage, sessionStorage ou persistência em banco.

1. O navegador abre `/`; `frontend (door 1)` carrega a experiência de visitante
   em Next.js/Node e mantém músicas e planejamento na memória da página.
2. A pessoa adiciona músicas ou importa TXT; `frontend` (door 1) valida o formato
   atual e mantém a biblioteca temporária. A pesquisa local do planejador usa
   somente essa biblioteca.
3. Para enriquecer uma música, `frontend` chama `library` (exists) pelo novo
   endpoint público de pesquisa/leitura; o adaptador MusicBrainz retorna dados
   transitórios e nenhum registro é salvo.
4. A pessoa monta um roteiro manualmente em `frontend` (door 1), usando as regras
   locais já existentes, ou envia opções e biblioteca a `repertoire` (exists)
   pelo novo endpoint de sugestão anônima. `SuggestionProvider` (exists) chama
   o provedor atualmente configurado; `repertoire` valida e retorna uma
   sugestão transitória, sem rascunho, snapshot ou ocorrência.
5. `frontend` mantém a resposta editável na memória e envia a folha ao recurso
   de impressão do navegador para imprimir ou salvar em PDF.
6. Uma atualização ou fechamento da página termina a sessão temporária. Os
   endpoints de conta existentes permanecem protegidos e sem links na jornada
   pública.

```mermaid
sequenceDiagram
    actor V as Visitante
    participant W as Frontend Next.js
    participant L as Library Spring
    participant M as MusicBrainz
    participant R as Repertoire Spring
    participant G as SuggestionProvider
    V->>W: 1. Abre / e inicia sessão em memória
    V->>W: 2. Adiciona músicas ou importa TXT
    W->>L: 3. GET /api/musicbrainz-recordings?title&artist
    L->>M: Pesquisa e consulta metadados
    M-->>L: Correspondências/metadados
    L-->>W: 3. Resultado transitório
    V->>W: 4. Pede uma sugestão de roteiro
    W->>R: POST /api/repertoire-suggestions
    R->>G: Prompt com opções e músicas da sessão
    G-->>R: Seleções propostas
    R-->>W: 4. Roteiro validado, sem persistência
    V->>W: 5. Imprime ou salva em PDF
    V->>W: 6. Recarrega ou fecha a página
    W-->>V: Sessão encerrada; nenhuma música ou roteiro é restaurado
```

**Changes underneath**

| Front | What changes |
| --- | --- |
| frontend | Expo Router/React Native Web sai; Next.js App Router, React e componentes HTML/CSS assumem a interface web responsiva. |
| guest planning | A sessão de visitante é estado volátil de página; os fluxos atuais com conta continuam separados e sem link no modo gratuito. |
| stored data | Nada novo é persistido; nenhuma tabela ou migration é adicionada. |
| readers | `/` abre a jornada anônima; telas de conta preservadas ficam fora da navegação pública. |
| build | Scripts, variáveis públicas, instruções locais e check do frontend no GitHub Actions passam de Expo Web para Next.js Node. Configuração de deploy AWS continua para outra etapa. |

```mermaid
erDiagram
    VISITOR_SESSION ||--o{ SESSION_SONG : contains
    VISITOR_SESSION ||--o| SESSION_REPERTOIRE : drafts
```

New: nada persistido; `VISITOR_SESSION`, `SESSION_SONG` e `SESSION_REPERTOIRE`
existem somente em memória no navegador. One-way constraints: backend não cria
entidades, tabelas ou snapshots para visitantes.

```mermaid
stateDiagram-v2
    [*] --> EmptySession: abre / ou recarrega
    EmptySession --> LibraryReady: adiciona músicas ou importa TXT
    LibraryReady --> ManualDraft: escolhe montagem manual
    LibraryReady --> AiRequest: solicita sugestão
    AiRequest --> AiDraft: recebe sugestão válida
    AiRequest --> LibraryReady: erro ou biblioteca/duração insuficiente
    ManualDraft --> Printed: imprime ou salva em PDF
    AiDraft --> Printed: imprime ou salva em PDF
    EmptySession --> [*]: fecha página
    LibraryReady --> [*]: fecha página
    ManualDraft --> [*]: fecha página
    AiDraft --> [*]: fecha página
    Printed --> [*]: fecha página
```

## Surface

| Route | In | Out | Status | Who |
| --- | --- | --- | --- | --- |
| `GET /api/musicbrainz-recordings?title={title}&artist={artist}` | `title`, `artist` obrigatórios | lista de `MusicBrainzRecording` | `200`, `400` input inválido, `502` provedor indisponível/erro | anyone |
| `GET /api/musicbrainz-recordings/{recordingId}` | ID de gravação | `MusicBrainzMetadata` transitório | `200`, `404` gravação ausente, `400` ID inválido, `502` falha externa | anyone |
| `POST /api/repertoire-suggestions` | duração 60/120/180 min, 1–3 sets, gênero/intenção e músicas temporárias com `songId`, título, artista e duração opcional em segundos | `{songs:[{songId,stage,setNumber}]}` | `200`, `400` entrada/capacidade inválida, `502` resposta inválida do provedor, `503` IA indisponível, `429` quando o limite público for configurado | anyone |
| `GET /`, `/login`, `/register`, `/email-confirmation`, `/password-reset`, `/profile`, `/library` | navegação web | páginas Next correspondentes | `200`; chamadas protegidas sem sessão continuam para login conforme contrato atual | anyone; `/` é a jornada visitante; páginas de conta sem links públicos |

## Landing

| One-way door | Literal shape | Alternative rejected |
| --- | --- | --- |
| Framework web | Next.js App Router executado por Node.js; chamadas de domínio do navegador seguem diretamente ao Spring Boot | Manter Expo web não atende à direção web aprovada; fazer do Next um BFF acrescentaria uma camada de API sem necessidade atual. |
| Sessão gratuita | Estado somente em memória da página; perde-se ao fechar ou recarregar; não usa storage do navegador nem banco | Salvar rascunho localmente ou criar conta temporária contradiz o uso sem conta e sem salvamento decidido pelo usuário. |
| Sugestão anônima | Novo `POST /api/repertoire-suggestions` público, validado pelo backend e sem persistência; usa o `SuggestionProvider` e as validações de duração/set existentes | Reutilizar `/api/ai-repertoire-drafts` exige JWT e grava rascunhos; aceitar estado/plano indicado pelo cliente não autentica o visitante. |
| Pesquisa anônima MusicBrainz | Novos `GET /api/musicbrainz-recordings` e `GET /api/musicbrainz-recordings/{recordingId}` públicos, com retorno transitório | Usar endpoints atuais exige música persistida e conta; chamar MusicBrainz pelo navegador exporia o controle da integração e evitaria o limite central atual. |

- Nenhuma migration, tabela, plano pago, cobrança, métrica ou histórico é criado.
- O endpoint público de IA não pode ir à produção antes de configurar limites de
  uso na borda AWS; limite numérico e serviço serão definidos no plano AWS.
- A publicação também fica bloqueada até revisar os termos/licenças aplicáveis
  a MusicBrainz e a política de dados do provedor de IA para este uso público.

## Criteria

### S1: Migrar o frontend web para Next.js (P1)

O build e as telas atuais funcionam em Next.js no runtime Node, mantendo os fluxos de conta para integração futura sem mostrá-los na navegação gratuita.

**Acceptance Criteria**

1. WHEN a pessoa abre `/` THEN o sistema SHALL renderizar a experiência gratuita de visitante sem consultar perfil, exigir login ou redirecionar para `/login`.
2. WHEN a pessoa segue links da jornada pública THEN o sistema SHALL não exibir link, botão ou etapa de login, cadastro ou perfil.
3. WHEN a pessoa abre diretamente uma rota de conta preservada THEN o sistema SHALL exibir o fluxo Next correspondente e manter as chamadas Spring e o contrato atual.
4. WHEN o projeto frontend instala, valida tipos, testa, lint e constrói THEN os comandos `npm ci`, `npm run typecheck`, `npm test`, `npm run lint` e `npm run build` SHALL terminar com código 0; o build SHALL produzir saída Next.js para Node e não depender de `frontend/dist` Expo.
5. WHEN o workflow frontend do GitHub Actions é executado THEN SHALL instalar dependências e executar typecheck/build do Next sem usar comandos Expo ou exigir segredos.
6. WHEN a página principal é aberta em viewports de 360 px e 1280 px THEN SHALL preservar a hierarquia visual atual, permitir uso completo sem overflow horizontal e manter textos do catálogo pt-BR.
7. WHEN a pessoa usa os campos e controles web THEN SHALL preservar navegação por teclado, rótulos acessíveis e mensagens visíveis via catálogo central.

### S2: Usar biblioteca e repertório temporários (P1)

Uma pessoa sem conta monta uma biblioteca temporária a partir de músicas digitadas ou de um arquivo e prepara repertório manualmente.

**Acceptance Criteria**

1. WHEN a pessoa informa uma música manualmente THEN SHALL adicioná-la à biblioteca temporária sem enviar essa inclusão ao backend ou banco.
2. WHEN a pessoa envia um TXT/CSV THEN SHALL aceitar o formato atual de duas colunas (`título, artista`), no máximo 50 linhas não vazias, CSV com aspas e deduplicação conforme AD-002.
3. IF uma linha do arquivo for malformada THEN o sistema SHALL rejeitar o arquivo inteiro, indicar os números de linha inválidos e manter a biblioteca temporária anterior.
4. WHEN a pessoa pesquisa músicas no planejador manual THEN SHALL procurar apenas na biblioteca da sessão e permitir incluir/remover faixas e ordená-las nos sets permitidos.
5. WHEN uma música é pesquisada no MusicBrainz THEN o frontend SHALL enviar título e artista ao Spring, exibir correspondências e aplicar uma correspondência escolhida somente à música já presente na biblioteca temporária.
6. WHILE buscas MusicBrainz são processadas THEN o backend SHALL respeitar intervalo mínimo de 1,2 segundo entre chamadas externas e retornar resultados sem gravar entidades.
7. IF MusicBrainz não encontrar correspondência ou estiver indisponível THEN SHALL manter o título/artista informado, mostrar erro/estado de nova tentativa e não adicionar uma faixa descoberta externamente à biblioteca.
8. WHEN o visitante consulta gêneros ou parâmetros do show THEN SHALL apresentar as opções existentes, duração de 60, 120 ou 180 minutos e de 1, 2 ou 3 sets.
9. WHEN o visitante abre a sessão THEN SHALL não ver histórico, snapshots, ocorrências, métricas “Toda hora” ou “Faz tempo”.

### S3: Sugerir, revisar e imprimir sem persistir (P1)

Uma pessoa com biblioteca temporária pode receber uma sugestão da IA, revisá-la e imprimir o resultado sem criar dados persistidos.

**Acceptance Criteria**

1. WHEN a pessoa pede sugestão THEN o frontend SHALL enviar ao Spring somente opções do show e músicas da biblioteca temporária, incluindo duração em segundos ou `null`.
2. WHEN o visitante não autenticado chama `POST /api/repertoire-suggestions` com entrada válida THEN o backend SHALL responder `200` com IDs de músicas da entrada, momentos e sets validados, sem ler/escrever drafts, contas, snapshots ou ocorrências.
3. IF a soma das durações conhecidas da biblioteca for inferior à duração selecionada THEN o backend SHALL responder `400` com código `LIBRARY_DURATION_INSUFFICIENT` sem chamar `SuggestionProvider`.
4. IF o provedor retornar música ausente, ID repetido, set/momento inválido ou duração conhecida abaixo da meta THEN o backend SHALL rejeitar com `502`, usando erro estável, e não persistir a resposta.
5. WHEN a IA está indisponível ou não configurada THEN o backend SHALL responder `503` e o frontend SHALL preservar músicas e opções temporárias para nova tentativa.
6. WHEN a sugestão é recebida THEN o frontend SHALL deixar o roteiro editável na sessão e permitir impressão/salvamento em PDF pela caixa de impressão do navegador.
7. WHEN a pessoa recarrega `/` ou fecha a página e a abre novamente THEN o sistema SHALL começar com biblioteca e roteiro vazios, sem restaurar dados.
8. WHEN a biblioteca temporária ou roteiro é alterado THEN SHALL não criar registro em tabelas de conta, biblioteca, drafts, repertórios, ocorrências ou métricas.
9. WHEN o visitante solicita IA THEN SHALL exibir aviso do catálogo pt-BR informando que títulos, artistas, durações e opções do show são enviados ao provedor configurado para gerar a sugestão.
10. WHEN chamadas existentes de conta são executadas sem o contexto visitante THEN SHALL manter autenticação e autorização atuais; apenas as três rotas anônimas especificadas nesta seção de Surface dispensam JWT.

### S4: Remover dependências e documentação Expo da entrega web (P1)

O repositório apresenta a stack Next.js, comandos Node e caminhos de build que correspondem ao produto entregue.

**Acceptance Criteria**

1. WHEN `npm ls expo expo-router react-native react-native-web` é executado no frontend THEN SHALL não listar esses pacotes como dependências de runtime.
2. WHEN uma pessoa segue o README frontend THEN SHALL encontrar comandos Next.js para desenvolver, testar tipos e construir em Node.js.
3. WHEN agentes leem `frontend/AGENTS.md` e `docs/arquitetura.md` THEN SHALL encontrar instruções Next.js/React web, o Spring como backend e ausência de plano de deploy AWS nesta etapa.
4. WHEN `docs/github-flow.md` é lido THEN SHALL descrever o build/check Next.js e registrar AWS como etapa futura, sem orientar Vercel/Render nem variáveis `EXPO_PUBLIC_*`.
5. WHEN a rota antiga `/demo` é solicitada THEN o Next SHALL retornar 404; o protótipo antigo não será incorporado ao fluxo público.

## Out of scope

| Excluded | Why |
| --- | --- |
| Planos pagos, cobrança e escolha de modelos/provedores premium | O usuário decidiu adiar decisões do produto pago. |
| Métricas e histórico no visitante | Não há ocorrências persistidas no modo gratuito. |
| Guardar visitante em banco, localStorage ou sessionStorage | O usuário escolheu estado volátil até recarregar/fechar. |
| Implementar CI/CD ou provisionar AWS | A etapa seguinte será planejar serviços, limites, deploy e infraestrutura AWS após concluir Next e modo gratuito. |
| App mobile nativo | A experiência alvo é web responsiva; não há uso previsto de APIs nativas. |
| Adicionar músicas descobertas pelo MusicBrainz | MusicBrainz só enriquece músicas fornecidas pelo visitante. |

## Assumptions

| Assumption | Chosen default | Rationale | Confirmed? |
| --- | --- | --- | --- |
| Busca manual de músicas | Pesquisar a biblioteca da sessão; usar MusicBrainz somente para pesquisar metadados de títulos que o visitante já informou | Preserva a regra de biblioteca e o uso existente do catálogo externo | y - usuário confirmou consulta ao MusicBrainz |
| Visibilidade das telas de conta | Migrar e manter rotas/código de conta, mas não incluir links ou passos para elas na navegação gratuita | Usuário confirmou “preserva, mas não exiba” | y |
| Entrada manual e arquivo | Manter campos atuais e importação TXT/CSV em até 50 linhas não vazias | Produto já documenta o formato e o limite | y - fluxo atual |
| Dados após refresh | Recomeçar com sessão vazia; estado existe somente em memória React da página | Usuário confirmou perda ao recarregar ou fechar | y |
| Provider IA | Reusar `SuggestionProvider` e configuração atual; não habilitar chamadas externas reais nos testes | Só existe o backend gratuito atual; plano pago está adiado | y |
| Páginas interativas | Usar componentes cliente do Next para a experiência, mantendo Node como runtime de hospedagem e Spring como API | Telas são interativas e os dados atuais vêm do browser/API | n - default recomendado |

**Open questions:** blocks go-live — configurar limite de requisições e orçamento para endpoints públicos anônimos no plano AWS; confirmar termos/licenças MusicBrainz e tratamento de dados do provedor de IA antes de publicar.

## Differences from the source

| Source shows | Product shows | Confirmed |
| --- | --- | --- |
| `/` redireciona visitantes sem sessão para `/login` | `/` abre a jornada gratuita anônima | y - AD-015 |
| A biblioteca autenticada oferece drafts salvos e métricas | A jornada pública usa apenas biblioteca/roteiro voláteis; métricas não aparecem | y - AD-015 |
| O repositório ainda contém `/demo` apontando para protótipo | `/demo` retorna 404 e não é incluído na aplicação pública | y - usuário confirmou que o protótipo saiu de cena; AD-009 |

## Sources

- `docs/produto.md` - binding - regras atuais de conta, biblioteca, repertório, arquivos, MusicBrainz e IA.
- `docs/decisoes.md` AD-002, AD-009, AD-010, AD-011 e AD-015 - binding - importação, layout, duração, nomes do MusicBrainz e modo gratuito.
- `frontend/src/app/library.tsx` e `frontend/src/components/account-ui.tsx` - binding - interface e controles atuais a preservar/adaptar.
- User conversation - binding - Next.js/Node, Spring Boot como backend direto, uso gratuito sem conta, estado volátil, MusicBrainz, IA e impressão PDF.
