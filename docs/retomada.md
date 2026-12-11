# Ponto de retomada

Atualizado em 11/12/2026.

### S6 geração do Gemini validada localmente

O SDK retornava 404 porque as opções da geração de visitante selecionavam
`gemini-2.5-flash`. O adaptador agora aplica o modelo configurado
(`gemini-3.5-flash-lite`) nessas opções junto ao limite de saída.
O teste de regressão falhou antes da correção e passou na suíte de 84 testes.
Pelo proxy local do frontend, a geração real retornou HTTP 200 e selecionou
as 12 músicas fictícias da solicitação para um set de 60 minutos.
O push e o deploy de QA foram autorizados com essa validação local.
A revisão de cold start fica para depois do teste em QA.

### S6 controles do Gemini implementados localmente (11/12/2026)

A AD-025 aprovou três gerações diárias por visitante e teto de gasto de R$ 0.
A V9 registra apenas o total diário por navegador e o total global. Os dois
contadores são reservados atomicamente antes do envio. A configuração pública
exige confirmação de projeto gratuito, teto global, limite de bytes do
prompt e limite de tokens de saída. Os valores finais ainda dependem da
cota efetiva do projeto no Google AI Studio e de medição. A IA pública segue
desligada. As alterações desta etapa ainda estão no workspace local.

A jornada em produção foi exercitada no Chromium a 360, 390 e 1280 px.
Passaram catálogo, CSRF seguro, bloqueio de biblioteca autenticada sem sessão,
inclusão, TXT, busca, montagem, PDF e descarte das músicas e do roteiro ao
recarregar. O MusicBrainz respondeu a uma busca e lookup reais. A interface
também retomou a fila após HTTP 503 simulado. O cliente do backend mantém
requisições serializadas com intervalo mínimo de 1,2 s. O Render não retornou
eventos de suspensão na consulta. A amostra foi funcional, sem teste de carga.
Contas por email ficaram fora da jornada e não houve gravações em bancos
remotos. A fumaça também passou em QA com MusicBrainz simulado. O snapshot
QA D-1 continua pendente.

No PostgreSQL 17 descartável, Flyway aplicou V1 a V9. Seis pedidos concorrentes
para o mesmo visitante reservaram exatamente três vagas. O teto global de
prova foi atingido por outro visitante, e a rejeição individual preservou
o contador global. O cookie de visitante é assinado e os pedidos iniciais com
o mesmo cookie CSRF recebem o mesmo identificador. O container descartável
foi encerrado.

Passaram 83 testes do backend, 29 do frontend, typecheck e lint. Um provedor
local simulado confirmou uma tentativa para HTTP 503 no SDK e na política
de retentativa do Spring AI.

Em QA, no teste após ociosidade, a página retornou 200 em 12,3 s, mas o proxy
do catálogo não respondeu dentro dos 120 s totais. O backend respondeu
diretamente em 4,4 s. Com ele ativo, o proxy respondeu em 0,53 s.
Na URL pública, após a janela de ociosidade, a página respondeu em 12,3 s
e o proxy também excedeu os 120 s totais. A promoção pública segue pendente
da revisão do cold start.

O usuário confirmou que a chave local é de um projeto Free, pediu configurar
QA e produção e autorizou push e deploy de QA quando a geração local passar.
O Render confirmou que os dois backends têm a chave. Os parâmetros de teste
foram salvos sem deploy com até 10 gerações globais por dia por ambiente,
32.000 bytes de prompt e 4.096 tokens de saída. A chave e o modelo responderam
HTTP 200 à geração direta com texto fictício. A integração local via SDK
ainda retornou HTTP 400 e permanece em diagnóstico.

### S5 Render público validado (11/12/2026)

Os serviços `faz-pra-mim-frontend` e `faz-pra-mim-backend` foram criados no
Render como Docker Free na Virginia, vinculados a `main` e com auto-deploy
desligado. O frontend foi renomeado e manteve a URL
`https://faz-pra-mim.onrender.com`. O deploy inicial de `8440e7c` ficou
ativo no frontend. O backend
falhou na primeira inicialização, antes de receber as variáveis privadas
do Neon `production` e o segredo JWT. A IA segue desligada.

A CI ganhou um job que solicita os dois deploys pelo SHA do push em
`main` após ambos os checks. O teste local do contrato do YAML e do Bash
com hooks simulados passou, assim como os 29 testes de frontend. O usuário
confirmou ter salvo os dois Deploy Hooks no GitHub. O Render confirmou o
health check `/api/genres` do backend e a presença das quatro variáveis
privadas. O novo deploy de `8440e7c` falhou porque o Spring rejeitou
`DB_URL` sem prefixo JDBC. Após adicionar o prefixo, outro deploy falhou
porque a URL ainda continha usuário e senha e o driver interpretou parte
da credencial como porta. Como o erro registrou a senha no log do Render,
ela precisa ser rotacionada no Neon e atualizada em `DB_PASSWORD`.
Após remover as credenciais da URL JDBC e ajustar `channelBinding`, o
deploy `dep-dcdo8kek1f9s739blm4g` ficou ativo. Os dois serviços públicos
estão em `8440e7c`. Pela URL pública, `/`, `/api/genres` (seis gêneros)
e `/api/csrf-tokens/current` retornaram 200. O cookie CSRF chegou com
`Secure` e `SameSite=Lax`, e `/api/songs` sem sessão respondeu 401.
A rotação da senha e o host exato da branch não foram confirmados pelo
conector. O Render confirmou o health check `/` do frontend.

O commit `fcb4a78` passou no QA e entrou em `develop` pela
[PR #5](https://github.com/israel-bastos/faz-pra-mim/pull/5). A
[PR #6](https://github.com/israel-bastos/faz-pra-mim/pull/6) promoveu
`8c1ffcb` para `main`. Os dois checks e o job de Deploy Hooks passaram na
[CI em main](https://github.com/israel-bastos/faz-pra-mim/actions/runs/48719509460).
O Render confirmou o mesmo SHA ativo no backend e no frontend, ambos
acionados por hook. Os testes públicos foram repetidos com os mesmos
resultados. A validação completa da jornada e a revisão de cotas ficam
para S6 e S7.

### S4 promoção validada (11/12/2026)

A [PR #1](https://github.com/israel-bastos/faz-pra-mim/pull/1) leva
`feature-render-qa-test` a `develop` com o SHA `2466926`.
`Frontend checks` e `Backend checks` passaram na
[execução da CI](https://github.com/israel-bastos/faz-pra-mim/actions/runs/48710747366).
Após o usuário tornar o repositório público, os dois checks passaram a ser
obrigatórios em `develop` e `main`, inclusive para administradores. A PR #1
entrou em `develop` por squash no commit `e20a5ef`. O GitHub bloqueou a
[PR #2 de promoção](https://github.com/israel-bastos/faz-pra-mim/pull/2)
enquanto os checks estavam pendentes. Após os dois passarem, a PR foi mesclada
em `main` no commit `2b6ec70`. A CI após o merge falhou apenas no envio do
artefato web porque a pasta `.next` é oculta. A [PR #3](https://github.com/israel-bastos/faz-pra-mim/pull/3)
corrigiu o envio em `develop` no commit `7187575`, com mensagem em português,
e a [PR #4](https://github.com/israel-bastos/faz-pra-mim/pull/4) promoveu a
correção após os checks. A [CI em `main`](https://github.com/israel-bastos/faz-pra-mim/actions/runs/48711898295)
passou no commit `8440e7c` e publicou `frontend-web` e `backend-jar`.
O deploy público no Render pertence à S5.

### S3 Render QA validada (11/12/2026)

O commit inicial `87542b9` está na `main` local e no GitHub. A branch
`develop` e `feature-render-qa-test` foram publicadas no GitHub a partir
dele. A implementação da S3 começou em `feature-render-qa`. O usuário autorizou validar QA com a
branch Neon `qa` atual e definir o snapshot D-1 em etapa separada.
O workflow de QA recebe pushes de `feature-*-test` e só registra o SHA
como publicado depois de conferir que os dois deploys estão ativos.
Os serviços Free `faz-pra-mim-backend-qa` e `faz-pra-mim-frontend-qa`
foram criados na Virginia com auto-deploy desligado. O frontend aponta
para a URL do backend de QA. O usuário configurou os segredos no Render
e no GitHub. O primeiro push revelou um `DB_URL` que o Spring rejeitou
por falta do prefixo JDBC. O host foi confirmado na branch Neon `qa`,
database `production`, e o valor foi corrigido no Render.
Os dois deploy hooks publicaram o commit `2466926`, confirmado como
ativo nos dois serviços. O frontend retornou HTTP 200 em `/`,
`/api/genres` (seis gêneros) e `/api/csrf-tokens/current` (cookie
seguro). Localmente, passaram os 29 testes de frontend, a verificação
da estrutura YAML e a sintaxe Bash. O Render confirmou os health checks
`/api/genres` no backend e `/` no frontend, com auto-deploy desligado
nos dois serviços. Os dois deploys continuaram ativos após o ajuste.
O snapshot D-1 e a S4 permanecem para etapas separadas.

### Git local reinicializado (11/12/2026)

Após o usuário remover o Git local e o repositório GitHub anterior, o Git foi
reinicializado com `main` como branch inicial. A identidade Git já está
configurada. O índice está vazio e o primeiro commit fica para depois da
revisão do projeto. `develop` partirá desse commit. O Git confirmou que `.env`,
`.neon`, dependências e saídas de build estão ignorados, enquanto os exemplos
de configuração seguem disponíveis para versionamento. O deploy de QA do S3
depende do novo remoto e de uma branch `feature-*-test` publicada. Foi mantida
a decisão de um workspace Render para os ambientes de QA e produção.

### S1 e S2 Render + Neon concluídos (10/12/2026)

O usuário autorizou iniciar S1. Adicionados Dockerfiles multi-stage para Next.js
standalone/Node 22 e Spring Boot/Java 25, com contextos reduzidos por
`.dockerignore`; backend respeita `PORT` já configurado e escuta em todas as
interfaces pelo padrão Spring. O navegador usa `/api/*` na mesma origem; um
Route Handler Next encaminha método, query, corpo, cookies, CSRF e cookies de
resposta ao `BACKEND_URL` somente do servidor, sem cache. `GET /` e
`GET /api/genres` são os paths indicados para health checks do frontend e
backend. `docs/arquitetura.md`, `docs/decisoes.md` e `docs/github-flow.md` foram
alinhados ao proxy transparente.

Verificações executadas: 29 testes frontend, typecheck, lint e build Next
aprovados; imagens frontend e backend construídas. Os containers responderam
HTTP 200 em `/` com `PORT=3107`, `/api/genres` com `PORT=10000` e via proxy,
além de `/api/csrf-tokens/current`; CSRF retornou `Set-Cookie`. Backend também
subiu e respondeu sob limite de 512 MiB, com leitura de ~287 MiB e sem OOM. A
aplicação conectou ao PostgreSQL local e Flyway confirmou schema V8 sem novas
alterações. Containers de prova e PostgreSQL foram parados; volume mantido.

S2 foi autorizado pelo usuário e preparado no projeto Neon existente. O database
foi renomeado para `production`; as branches fixas `production` e `qa` estão
prontas em São Paulo (`aws-sa-east-1`) e cada uma tem database `production`.
Flyway está na V8. Inspeção JDBC confirmou em ambas as branches que todas as
tabelas de produto estão vazias, exceto `tb_genres`, com exatamente MPB, Pagode,
Pop Rock, Rock, Samba e Sertanejo; histórico Flyway preservado. O usuário
confirmou manter São Paulo, apagar qualquer outro dado e manter MPB, totalizando
seis gêneros. O backend Spring Boot iniciou na branch QA e encerrou normalmente;
nenhum teste automatizado foi executado em S2.

Nenhum serviço Render, workflow GitHub Actions ou segredo remoto foi criado.
S3–S7 continuam aguardando autorização própria. O `npm ci` do Docker em S1
registrou um aviso de 1 vulnerabilidade crítica no conjunto de dependências;
ela não foi investigada ou alterada.

Em 10/12/2026, o usuário acrescentou AD-024: branches de trabalho como
`feature-modal` usam PostgreSQL local com dados fictícios; a configuração local
atual aponta `.env` para `localhost:5432/fazpramim`. As fixtures fictícias
ainda não foram criadas. A versão de QA (`feature-*-test` no Render) deverá usar
a branch Neon `qa` como cópia D-1 de production, para o QA acessar dados reais
do produto antes da promoção. Hoje production e QA ainda só têm os seis
gêneros, então ainda não há registros reais para copiar. Nenhum banco foi
alterado por essa nova decisão; a rotina de atualização, os controles de acesso
e o tratamento de dados pessoais/credenciais/sessões/tokens continuam pendentes
antes de automatizar snapshots.

### Decisão vigente: Render + Neon para validação pública

O usuário escolheu Render para dois serviços Docker (Next.js e Spring Boot) e
Neon para PostgreSQL, com até 200 acessos/mês, acesso público e foco em não ter
desembolso enquanto valida o investimento. A decisão está em AD-021 e ADR-007;
o plano em etapas está em
`.specs/features/render-neon-public-validation/plan.md`. O plano AWS anterior foi
retirado conforme pedido e pode ser refeito se AWS voltar a ser considerada.

O usuário confirmou Virginia para Render e São Paulo para Neon; a comunicação
entre regiões usa rede pública com TLS. O projeto Neon existente `faz-pra-mim`
foi preparado em S2 com branches `production` e `qa`, database `production` e
apenas o catálogo aprovado. Nenhum serviço Render foi criado ou implantado.
O usuário acrescentou um ambiente Render de QA separado e este fluxo: branch de
trabalho local `feature-*` → branch `feature-*-test` baseada em `develop` → QA
no Render → PR para `develop` com checks → PR de promoção para `main` → deploy de produção via
GitHub Actions após checks aprovados. Escolheu um único par Render QA e uma
branch Neon QA fixa, compartilhados por todas as features e separados da
validação pública; uma feature por vez ocupa QA. AD-024 define PostgreSQL local
com dados fictícios na branch de trabalho e snapshot D-1 de production na QA.
O plano e o fluxo Git foram atualizados. A branch Neon QA foi criada em S2;
serviços Render, workflows, fixtures locais e rotina de snapshot continuam
pendentes. O app local continua desligado.

### Pesquisa inicial de Render + Neon que precedeu AD-021 (10/12/2026)

Após receber o plano AWS, o usuário propôs avaliar dois serviços Docker no
Render (Next.js e Spring Boot) e Neon PostgreSQL. Naquele momento era uma
consulta; AD-021 depois escolheu essa alternativa. Ela preserva a stack
e exige menos adaptação que Lambda. Render Free: 750 horas/mês compartilhadas
pelo workspace, suspensão após 15 min ocioso e retomada em cerca de um minuto;
dois serviços não têm 750 horas cada. Tráfego/build podem cobrar excedentes se
houver meio de pagamento; sem ele há suspensão conforme limites. SMTP 25/465/587
bloqueado no Free, afetando Gmail quando publicar contas. Free é apresentado
pelo Render para experimentação, sem recomendação de uso em produção.

Neon Free consultado: 100 CU-h/mês, 1 GB de armazenamento e 5 GB de egress por
projeto, pausa após 5 min ocioso. Preferir região próxima à do Render (que não
oferece São Paulo na lista consultada). Antes de adotar, provar Spring no limite
de memória do Free, pool/SSL/Flyway, consumo real e cookies/CSRF na mesma origem
por proxy HTTP de `/api`, sem regras de domínio no Next. Nenhum projeto remoto,
credencial ou arquivo de aplicação foi criado/alterado nesta avaliação.

### Plano AWS anterior retirado (10/12/2026)

O usuário pediu para retirar o plano AWS e recriá-lo somente se voltar a
considerar AWS. Os artefatos RFC e plano foram removidos; os detalhes abaixo
registram apenas o contexto histórico e não são a arquitetura vigente.
O usuário voltou a confirmar banco, agora por consumo. A proposta integralmente
AWS usa CloudFront em endereço HTTPS fornecido, Lambda Next standalone, Lambda
Spring Boot/Java 25 em containers ECR e Aurora PostgreSQL Serverless v2 privado.
Backend preserva JDBC/JPA/Flyway, sem novas regras no Next. Saída dual-stack/IPv6
sem NAT pago e fechamento das conexões para auto-pause são condições da prova,
não fatos testados. API e frontend na mesma origem preservam cookies e CSRF.

Cinco etapas: S1 viabilidade/créditos/orçamento sem criar recursos; S2 imagens e
testes locais; S3 prova AWS autorizada de banco/rede/cold start; S4 jornada HTTPS
completa; S5 proteção de gastos, operação, recuperação e abertura pública.
Nenhuma implementação ou recurso foi criado nesta entrega. O usuário quer
desembolso zero enquanto avalia investimento, tem estimativa de 200 acessos/mês
e informou US$ 100 de créditos. Não tratar isso como cobrança garantidamente zero.

AD-020 foi supersedida por AD-021; essa topologia nunca foi adotada. Pendências
que pertenciam à análise AWS: aprovar
arquitetura/orçamento da prova, verificar créditos e SCP/permissões em São Paulo,
testar IPv6 real dos provedores, pausa do Aurora, timeouts, limites IA/API e termos
dos provedores. A consulta anterior de EC2/RDS em sa-east-1 foi negada por SCP;
disponibilidade regional dos serviços não significa permissão na conta.

Verificações desta etapa: documentação oficial pesquisada; catálogo AWS confirmou
os recursos Lambda/RDS consultados em São Paulo, sem testar a conta;
o validador do plano AWS terminou com 0 erros e 1 aviso esperado
por questões abertas. `git diff --check` passou. Não houve deploy, prova de rede,
medição AWS, confirmação de créditos nem novos testes de aplicação. App local
permanece desligado. Não iniciar implementação sem autorização.

Último estado: usuário concluiu a validação e pediu para derrubar o app.
Frontend, backend e PostgreSQL Docker foram encerrados. HTTP local em 8081/8080
sem resposta e container PostgreSQL ausente da lista de containers ativos;
volume e dados preservados.

Na época, a solicitação pendente era concluir um plano de hospedagem. Ela foi
resolvida pelo plano Render + Neon acima, sem provisionar nem contratar serviços.
O usuário prevê no máximo 200 acessos/mês e quer desembolso zero até validar
o investimento. Rejeitou a estimativa de cerca de US$ 58/mês para EC2 + RDS.
Informou US$ 100 em créditos AWS: nessa estimativa seriam cerca de 52 dias,
antes de extras; validade, saldo e cobertura dos créditos não foram verificados.
Prefere São Paulo, publicação pública, banco novo e, caso use AWS paga no futuro,
frontend/backend na mesma EC2 e RDS separado. Aceitou CloudWatch inicialmente e
Prometheus/Grafana depois. Não aprovou limite de US$ 5/mês no Gemini; quer manter
custo zero. Alternativas gratuitas foram pesquisadas, sem selecionar fornecedor,
alterar arquitetura ou criar recursos. O plano e sua divisão em etapas ainda
não foram produzidos; preservar as condições mais recentes ao retomá-los.

Correção mais recente do usuário: quer estudar somente uma EC2 com containers
frontend/backend, sem banco e sem RDS, para a jornada anônima. Isso substitui a
preferência anterior por RDS no estudo inicial. O backend atual ainda exige
PostgreSQL na inicialização (JPA/Flyway/beans de conta) e no catálogo de gêneros;
um modo público sem banco precisaria ser planejado e testado, sem remover os
recursos autenticados do código. EC2 é cobrada por tempo ligado, não por número
de visitas. Na mesma base de preços consultada, EC2 t3a.small + EBS 20 GB + um
IPv4 somam aproximadamente US$ 28,74/mês antes de extras. Nenhuma alteração de
código, remoção de banco ou criação de recurso foi autorizada/executada.

Atualização posterior: o usuário voltou a querer banco e busca cobrança por
consumo para toda a hospedagem. Estudar frontend Next.js gerenciado, backend
Spring Boot em Lambda sob demanda e PostgreSQL por consumo. Aurora PostgreSQL
Serverless v2 com auto-pause em 0 ACUs e Neon Free/por consumo foram pesquisados
como alternativas, sem escolha aprovada. Aurora pausa a cobrança de capacidade,
mas mantém custos de dados/backup conforme uso; conexões abertas podem impedir
a pausa. Rede da Lambda, chamadas externas e cold starts entram no estudo.
A preferência atual por banco substitui a ideia anterior de modo sem banco.

Verificação local às 18h01 de 10/12: backend estava sem processo Java e não
respondia em 8080; PostgreSQL Docker seguia saudável. Backend reiniciado com
perfil `local`, Flyway validou as oito migrations sem alterações e
`GET /api/csrf-tokens/current` voltou a responder HTTP 200. A causa do
encerramento anterior não foi identificada.

Na sequência, frontend também estava sem responder em 8081. Reiniciado com
`npm run dev -- --port 8081`; a página `/` respondeu HTTP 200 e o endpoint
CSRF do backend continuou respondendo HTTP 200. Ambos ficaram ativos para uso
local. Sem inspeção visual nesta verificação.

## Próxima sessão: concluir migração Next.js e jornada gratuita

### Títulos na impressão e pendência de erros (10/12/2026)

Registrada em `docs/decisoes.md` a pendência de padronizar a apresentação dos
erros, ainda considerada confusa pelo usuário; ele vai avaliar a direção.
Não foi implementada uma nova padronização de erros nesta etapa.

Implementada AD-019: títulos de músicas no PDF e impressão iniciam cada palavra
com maiúscula, incluindo artigos/preposições/conjunções, como “Alvorada Voraz”
e “Smoke On The Water”. Formatação central em `frontend/src/export.ts`, aplicada
somente à saída impressa; biblioteca, importação e associação preservam valores.
Testes cobrem caixa alta/mista, acentos, pontuação, apóstrofos e números.

Verificações: 25 testes frontend, typecheck, lint e build de produção aprovados.
Playwright importou TXT com os títulos originais, classificou/adicionou músicas
ao roteiro e confirmou a formatação impressa e preservação da biblioteca.
PDF Chromium gerado, texto extraído com pypdf e renderização Poppler inspecionada:
os três títulos padronizados e sem localhost. Larguras 390/1280 sem overflow.
APIs de catálogo/consulta simuladas; sem chamadas reais a provedores. Backend
sem mudanças, suíte não repetida nesta etapa.

### Associação, gêneros e impressão ajustados (10/12/2026)

Implementada AD-018: não encontrada exibe X desabilitado e orientação manual;
falha de consulta mantém retry. Associação sem duração ganha aviso próprio.
Corrigida perda de duração presente na busca quando lookup da mesma gravação
retorna duração ausente, no visitante e no serviço autenticado, sem sobrescrever
valor manual nem copiar duração de outra versão. Inclusão, edição, filtro manual
e IA usam os seis gêneros do catálogo; filtro também preserva gêneros externos
existentes. Logo opcional PNG/JPEG/WebP até 2 MB, validada por formato/tamanho e
decodificação, só em memória, com prévia, remoção e impressão compacta no topo.
Impressão com margens ajustadas e orientação sobre cabeçalhos/rodapés nativos.

TDD reproduziu a perda de duração e as lacunas de interface antes das correções.
Verificações: 23 testes frontend e 81 backend aprovados; typecheck, lint e build
de produção aprovados. Playwright verificou X sem retry, retry só em falha,
duração da busca, aviso manual, catálogos, edição, logo válida/inválida/remoção,
perda do estado após recarregar e larguras 360/390/1280 sem overflow horizontal.
PDF Chromium gerado com cabeçalhos/rodapés habilitados, renderizado com Poppler
e inspecionado: logo compacta, roteiro legível e texto sem localhost. Outros
navegadores não verificados. Sem geração real de IA.

Consulta real via backend: primeira correspondência de Pais e Filhos/Legião
Urbana sem duração, outras gravações com tempos diferentes; One/U2 retornou
503 do provedor; I Want to Break Free/Queen trouxe duração na busca. Essas
consultas não alteraram músicas nem banco. Não assumir duração ausente como
bug nem transferir tempos entre versões.

Backend reiniciado com o código atualizado e perfil `local`; schema V8 validado,
sem migrations novas. Frontend em `http://localhost:8081` e endpoint CSRF em
`http://localhost:8080/api/csrf-tokens/current` confirmados com HTTP 200 e
mantidos ativos para revisão.

### Associação por música e alertas revisados (10/12/2026)

Após aprovar a direção visual, o usuário pediu ajustes de uso. A página agora
mostra estado de associação em cada música (fila, busca, sucesso ou falha), com
indicador animado durante a consulta e repetição no item. O botão superior de
retomar continua disponível. Correspondências exatas são aplicadas
automaticamente, preservando campos preenchidos; a área de revisão/aplicação de
metadados foi removida. A interface usa “repositório de músicas”, sem nomear o
provedor. Avisos de sucesso da biblioteca não aparecem na área de repertório.

A edição separa duração em minutos e segundos (0–59), mantendo duração ausente
como ausente. Gênero/estilo do show usa seleção, sem texto livre: MPB, Pagode,
Pop Rock, Rock, Samba e Sertanejo. `MusicGenre` define os nomes suportados no
backend; `tb_genres.name` continua como string e a V8 acrescenta MPB/Pop Rock.
`GET /api/genres` é público e ordenado, mantendo `/api/songs` protegido. A edição
também usa o catálogo e preserva um gênero já recebido externamente se houver.

Alertas destacados e dispensáveis acompanham as mensagens fixas. Erros da IA
distinguem conexão navegador/API, conexão com provedor, serviço não configurado,
falha do provedor, resposta inválida, duração insuficiente e quantidade de
músicas insuficiente para ocupar todos os sets. Capacidade insuficiente mostra
os minutos conhecidos e pretendidos; não se atribui problema de conexão a uma
resposta inválida. Os roteiros existentes são preservados.

Verificações: 21 testes frontend, typecheck, lint, build de produção,
`git diff --check` e 80 testes backend aprovados. Playwright verificou indicador,
repetição no item, associação automática, minutos/segundos, seleções de gênero,
alertas de causas distintas, preservação do roteiro manual e larguras
360/390/1280 sem overflow horizontal. Provedores externos simulados. HTTP real
confirmou catálogo público com os seis nomes, CORS e erros de capacidade antes
de qualquer chamada à IA. Não houve chamada real ao Gemini/MusicBrainz.

A V8 foi aplicada no PostgreSQL Docker local; Hibernate validou o schema.
Frontend `http://localhost:8081`, backend `http://localhost:8080` e banco na
porta 5432 permanecem ativos para validação. As decisões estão em AD-017.

### Layout com Tailwind disponível para validação (10/12/2026)

O usuário pediu uma interface mais bonita e fácil no celular e escolheu visual
o mais clean possível, com a Apple como referência. Tailwind CSS 4 foi instalado
com `@tailwindcss/turbopack`, conforme o guia da versão Next instalada. A jornada
pública agora tem duas abas na mesma página: **Músicas** e **Repertório**. Não há
etapas obrigatórias; a segunda reúne montagem manual/IA e roteiro editável.
Navegação inferior no celular, cores neutras, tipografia de sistema, formulário
de inclusão recolhível, controles amplos e modal de edição foram verificados.
Decisão registrada em AD-016; a direção visual anterior de AD-009 foi superada.

Verificações: 19 testes frontend, typecheck, lint, build de produção e
`git diff --check` aprovados. Playwright verificou as duas abas, inclusão,
classificação, edição/cancelamento por Escape, separação dos rascunhos, impressão,
importação com falha/retomada, aplicação de metadados, exclusão e estado vazio
após recarregar. Inspeção visual em 360, 390, 768 e 1280 px, sem overflow
horizontal; controles verificados com pelo menos 44 px de altura. APIs externas
simuladas; nenhuma chamada real ao Gemini ou MusicBrainz nesta verificação.
Backend sem mudanças de código nesta entrega; sua suíte não foi repetida.

A pedido do usuário, a aplicação completa ficou ativa para revisão:
frontend `http://localhost:8081`, backend local `http://localhost:8080` e
PostgreSQL Docker saudável na porta 5432. Frontend e endpoint CSRF responderam
HTTP 200, com CORS para `http://localhost:8081`. Flyway validou a V7 sem novas
migrations. Aguardando a avaliação visual do usuário.

### Lista de lacunas da jornada pública implementada (10/12/2026)

Os seis itens da lista foram implementados na página pública `/`:

1. Hierarquia visual com cabeçalho, biblioteca, modos manual/IA e folha do
   roteiro destacada, mantendo a paleta da interface anterior.
2. Edição do gênero da música em modal e filtro de gênero na montagem manual,
   separado do gênero de contexto da IA.
3. Classificação dos cinco momentos na biblioteca; a montagem manual aceita
   apenas músicas classificadas e permite escolher sets compatíveis.
4. Modal para editar título, artista, gênero e duração; exclusão confirmada
   remove a música também dos dois roteiros temporários.
5. Busca automática sequencial no MusicBrainz após importação/adição/correção
   de nomes, com progresso e retomada da fila após erro. Busca manual removida.
6. Revisão das correspondências exatas e aplicação explícita de metadados;
   preservação de campos preenchidos e escolhas manuais. Não encontradas são
   reunidas em modal, sem incluir músicas externas.

Os roteiros manual e da IA são separados em memória. O parser CSV agora rejeita
aspas malformadas e arquivos vazios, aceita BOM e indica linhas físicas inválidas.

Verificações desta entrega: 19 testes frontend, typecheck, lint e build de
produção aprovados. Playwright percorreu a jornada pública **sem login nem
cadastro**, com APIs MusicBrainz simuladas: erro/retomada de importação,
revisão/aplicação, edição, classificação, troca entre roteiros independentes,
exclusão, perda do estado ao recarregar e `/demo` retornando 404. Inspeção visual
em 360 e 1280 px sem overflow horizontal. A suíte geral inclui testes anteriores
de sessão com respostas simuladas para regressão; não houve login real nem
navegação autenticada, chamadas reais ao MusicBrainz/Gemini ou alterações de
banco nesta entrega.
O servidor de desenvolvimento foi encerrado após a verificação.

Prévia local reaberta em 10/12: frontend em `http://localhost:8081` e backend
Spring com perfil `local` em `http://localhost:8080`, conectados ao PostgreSQL
Docker saudável na porta 5432. Frontend e `/api/csrf-tokens/current` responderam
HTTP 200; CORS confirmou a origem `http://localhost:8081`. Flyway validou a V7
sem aplicar migrations. O usuário revisou a interface e confirmou que estava
adequada. Ao término, a pedido dele, frontend, backend e PostgreSQL Docker
foram encerrados; o volume e os dados do banco foram preservados.

O rascunho salvo, repertórios/histórico e métricas permanecem fora do fluxo
anônimo por decisão de produto; devem voltar na biblioteca autenticada Next,
conforme AD-015 em `docs/decisoes.md`.

Next.js App Router está instalado e servindo a aplicação no runtime Node. A
rota `/` tem uma jornada gratuita anônima em estado de página; existem endpoints
Spring transitórios para sugestão de IA e consulta MusicBrainz. A implementação
foi iniciada conforme `.specs/features/nextjs-guest-launch/plan.md`, mas ainda
precisa de revisão e fechamento dos critérios. Em particular, as telas Next
para conta são iniciais: a biblioteca autenticada ainda não preserva todos os
recursos que existiam na tela Expo. Não tratar a migração como concluída até
portar essa jornada. A migração autenticada deve restaurar especificamente o
rascunho salvo, repertórios/histórico e métricas **Toda hora**/**Faz tempo**;
esses recursos não fazem parte da tela anônima sem persistência. As regras e
implementação legada continuam documentadas em `docs/produto.md`,
`docs/decisoes.md` (AD-005–AD-007 e AD-015) e no código antigo de
`frontend/src/app/library.tsx`; a rota Next `/library` atual ainda não os expõe.

Verificações da etapa anterior da migração: `npm test` (14 testes),
`npm run typecheck`, `npm run lint`, `npm run build`, quatro classes de teste
backend direcionadas (8 testes no total), e `npm ls expo expo-router react-native
react-native-web --depth=0` sem dependências Expo/RN instaladas. A inspeção visual
automatizada não foi possível porque o host de navegador não estava disponível.
HTTP local confirmou `/` = 200 e `/demo` = 404. O servidor Next de
desenvolvimento foi encerrado.

Pendências antes de considerar toda a migração concluída: testar a integração
com as rotas Spring reais e portar as capacidades autenticadas descritas acima.
Parsing de CSV, estados de erro da fila e inspeção visual da jornada pública
foram verificados nesta entrega. Na etapa anterior, a suíte completa do backend
passou (75 testes); o primeiro
run revelou uma expectativa arquitetural que foi ajustada para permitir o caso
anônimo transitório, e o segundo run passou. `git diff --check` passou. Não
configurar CI/CD nem provisionar infraestrutura naquela etapa. Antes de
publicar endpoints anônimos, definir limites na plataforma escolhida e revisar
os termos MusicBrainz e o tratamento de dados do provedor de IA.

Registro histórico: AWS era considerada destino para uma etapa futura, mas essa
preferência foi substituída por AD-021. Planos pagos permanecem fora do escopo
da validação inicial.

### Último estado local verificado (08/12/2026)

- As jornadas principais do S5 passaram; `npm run typecheck` passou.
- Frontend respondeu HTTP 200 em `http://localhost:8081`; backend em `8080` e
  PostgreSQL Docker em `5432` com schema V7. Esses processos podem não estar
  mais ativos; estado não rechecado nesta sessão.
- A migration V7 foi aplicada no PostgreSQL local e Hibernate validou os
  mapeamentos.
- A senha de app Gmail compartilhada deve ser revogada e substituída antes de
  qualquer envio externo. O envio real pelo Gmail ainda não foi verificado.
- Uma chamada real exploratória ao Gemini recebeu HTTP 200; nenhuma chamada
  adicional foi feita. Consultar uso/custo antes de habilitar geração real em
  produção; manter testes do provedor simulados.
- O banco local contém dados de teste, inclusive uma conta `@example.test`.
  Não copiar conta, credenciais nem ocorrências para produção.
- Preservar alterações locais existentes; não restaurar nem descartar arquivos
  da árvore de trabalho.

- AD-012, abrir a edição da música em modal imediatamente, foi implementado.
  AD-011, nomes de músicas/artistas de importações TXT e MusicBrainz, também
  foi implementado: correspondências usam a grafia exata do MusicBrainz;
  ausências preservam a entrada do cliente; correção manual de título/artista
  desativa substituições futuras. Entradas manuais preservam seus nomes.

Em 08/12/2026, a edição de música passou a abrir em modal sobre a biblioteca,
com os dados carregados para edição e ações de salvar/cancelar. `npm run
typecheck` passou após a alteração; `git diff --check` não apontou problemas.
Testes não foram executados.

Em 08/12/2026, a migration V7 passou a marcar músicas importadas por TXT para
que correspondências automáticas usem os nomes exatos do MusicBrainz. O estado
é interno e deixa de permitir essa substituição após correção manual do título
ou artista. `SongMetadataServiceTest` e `SongLibraryServiceTest` cobrem a regra;
os 10 testes direcionados e a suíte completa do backend (67 testes) passaram,
assim como `npm run typecheck`. Em 08/12/2026, o backend local foi iniciado na
porta 8080; Flyway aplicou a V7 no PostgreSQL Docker local (versão atual V7) e
Hibernate validou os mapeamentos. O processo segue ativo para teste manual.

Em 08/12/2026, `npm run typecheck` foi executado em `frontend/` e passou
(`tsc --noEmit`, código de saída 0). Isso atualiza o registro posterior de S5
que dizia que o comando continuava falhando por tipos gerados do Expo Router.
Nesta mesma data, os comentários acentuados do `.env` local foram corrigidos;
os valores das variáveis não foram alterados.

Em 08/12/2026, a geração por IA passou a exigir que a soma das durações
cadastradas na biblioteca cubra a meta selecionada e que a resposta do Gemini
também alcance essa meta; faixas sem duração contam como zero. A biblioteca
insuficiente é bloqueada antes da chamada ao provedor, e uma resposta curta é
rejeitada preservando o rascunho. A decisão está em AD-010. Os testes focados
de `AiPlannerServiceTest` passaram (11 testes); a nova verificação ainda não foi
exercitada com uma chamada real ao Gemini.

Em 08/12/2026, o prompt da sugestão por IA foi reforçado para tratar a duração
escolhida como meta principal do tempo total tocado, orientar a seleção de
faixas suficientes e excluir intervalos do cálculo. A lista do rascunho de IA
também passou a exibir a duração conhecida de cada música ou “Não informado”.
Em seguida, conforme AD-010, a capacidade total conhecida da biblioteca e a
duração conhecida das músicas sugeridas passaram a ser validadas antes de salvar
o resultado. A geração é bloqueada sem chamar o Gemini quando a biblioteca é
insuficiente; sugestões curtas não substituem o rascunho atual.

Na próxima conversa, iniciar pelo planejamento de publicação e confirmar as
pendências listadas acima. Não executar deploy nem alterar provedores sem antes
fechar e revisar um plano concreto com as decisões de banco, ambientes,
domínios e segredos.

Em 04/12/2026, a configuração específica do Neon foi removida por solicitação
do usuário. A inicialização anterior do backend local havia lido apenas a
versão das migrations no Neon, sem alterar dados. As referências abaixo ao
Neon registram o histórico anterior e não são instruções vigentes.

### Fatia S2 concluída

S2 do plano `.specs/features/application-completion/plan.md` foi concluída em
01/12/2026. Os módulos confirmados (`account`, `library`, `repertoire`,
`common`) estão registrados em `docs/mapa-dominios.md` e
`docs/arquitetura.md`; as classificações de subdomínios permanecem hipóteses.
Planejador manual/IA, controllers, DTOs e persistência foram movidos de `library`
para `repertoire`. `LibrarySongQuery`/`LibrarySong` são o contrato de leitura de
músicas; Gemini fica atrás de `SuggestionProvider` e `GeminiSuggestionProvider`.
O handler de importação TXT também passou de `common` para `library.adapters.web`.

`ArchitectureBoundaryTest` verifica as dependências entre contextos, a
independência de `common` e o uso do contrato de consulta pela aplicação de
repertório. Os 22 testes direcionados de arquitetura, planejamento, MusicBrainz
e Gemini passaram, assim como a suíte backend completa (58 testes). Os testes
verificam falhas de configuração, do provedor e de respostas inválidas com
códigos estáveis e sem sobrescrever o rascunho; duração desconhecida é enviada
como `null`. MusicBrainz inicia chamadas com pelo menos 1,2 s de intervalo. A
fila do frontend mantém o item que falhou e pode ser retomada pelo botão de
repetir. Nenhuma chamada paga ao Gemini foi feita.

Próxima etapa do plano: S3, ciclo editável de repertórios salvos e ocorrências.

### Fatia S3 implementada

Repertórios salvos agora têm versão operacional editável com título obrigatório,
enquanto cada criação manual ou por IA grava uma ocorrência independente com
cópia dos fatos das músicas. A API permite listar, consultar, editar e excluir
repertórios por conta; edição aceita título, ordem dentro dos sets e troca por
música da biblioteca com a mesma classificação. Exclusão mantém a ocorrência.
O frontend solicita título para os dois fluxos e oferece edição de título/ordem,
troca de música compatível e exclusão.

A migration V6 limpa somente os snapshots anteriores, renomeia as tabelas para
ocorrências e cria as tabelas de repertório salvo e músicas copiadas. Em
01/12/2026 ela foi aplicada no PostgreSQL Docker local: Flyway chegou à V6,
Hibernate validou os mapeamentos e o backend iniciou. Permaneceram 1 conta e 8
músicas; os 2 snapshots de teste foram removidos conforme autorização do
usuário. O backend foi encerrado após a validação. Testes backend direcionados e
suíte completa (64 testes) passaram; o build web passou após os controles de
edição da tela. `npm run typecheck`
continua falhando apenas pelas rotas Expo Router
ausentes já registradas nesta retomada (`/login`, `/profile`, `/register` e
`/password-reset`).

Incidente de configuração durante a validação: a primeira inicialização do
perfil local importou `DATABASE_URL`/`DATABASE_URL_UNPOOLED` do `.env` e aplicou
a V6 na branch Neon, que estava na V5. A inicialização seguinte apenas leu a
V6. A contagem de snapshots anterior à migração remota não foi consultada; como
a V6 apaga as tabelas antigas de snapshots, verificar se havia dados e se há
backup recuperável antes de qualquer ação remota adicional. O PostgreSQL Docker
local foi confirmado separadamente na V5 antes da sua migração e está agora na
V6.

Por solicitação explícita do usuário, os repertórios e ocorrências foram limpos
nos dois bancos; já estavam vazios. Em seguida, o usuário esclareceu que também
queria remover contas e músicas. Foi executado `TRUNCATE tb_account_profiles
CASCADE` em ambos, limpando credenciais, tokens, sessões, músicas, rascunhos,
repertórios e ocorrências. Verificação final: zero registros de usuário nos
dois bancos; as quatro linhas do catálogo de gêneros e o histórico Flyway V6
foram preservados. A contagem anterior à migration remota não permite
determinar se snapshots antigos existiam antes de V6.

### Fatia S4 implementada

O histórico da biblioteca agora carrega as ocorrências imutáveis da conta e
calcula localmente frequência, última aparição, periodicidade média e músicas
distintas por artista usando somente a biblioteca atual. A tela oferece **Toda
hora** (cinco ou mais aparições, com alerta ao atingir exatamente cinco em uma
música) e **Faz tempo** (itens nunca registrados primeiro). Artistas são
agrupados por caixa e espaços sem alterar o rótulo original; acentos e
pontuação seguem significativos. Não foram criados agregados no banco.

`npm test` passou (7 testes), `npm run typecheck` passou e `npm run build`
exportou a web. Os testes incluem contagem única por ocorrência, agrupamento de
artista, acentos, periodicidade e itens sem histórico. O runner Node exibiu
avisos sobre a configuração de módulos, sem falhas. Próxima etapa: S5, estados e
jornadas da interface.

### S5 em consolidação

Continuação em 04/12: campos reutilizáveis de conta agora indicam ao navegador
o preenchimento apropriado para email, senha e telefone. No perfil, os campos
e a ação de salvar só aparecem após a leitura bem-sucedida; em falha, os dados
vazios não podem ser enviados acidentalmente. As abas principais declaram o
contêiner de abas e os filtros de métricas declaram o grupo de opções para
tecnologias assistivas. O modal de repertório salvo mostra erros e confirma a
exclusão antes de remover o item; salvar/excluir impedem ações duplicadas. O
perfil oferece nova tentativa se a leitura falhar. O `tsconfig.json` exclui os
testes Node do typecheck Expo; `npm run typecheck` passou e `npm run build`
exportou a web. `npm run lint` terminou sem erros, com um aviso preexistente de
dependências do hook na tela principal. Não rodei testes.

A skill Playwright foi habilitada com `npm run setup` em sua pasta global. A
inspeção visual cobriu login, cadastro, recuperação, confirmação e as três abas
principais da biblioteca nos viewports de 360 e 1280 px. Em todas as páginas e
abas inspecionadas, `documentElement.scrollWidth` correspondeu à largura do
viewport; não houve overflow horizontal. A tela da biblioteca usou respostas
de API simuladas em memória, sem consultar nem alterar dados locais/remotos.
As jornadas principais do S5 foram percorridas ponta a ponta no backend local.
A entrega real pelo Gmail permanece sem verificação; o fluxo de confirmação foi
validado com SMTP capturado localmente.

Em 04/12, Playwright percorreu jornadas integradas no PostgreSQL local V6:
cadastro, confirmação por SMTP capturado localmente, sessão automática, login,
perfil, importação TXT, classificação, criação/edição/exclusão de repertório
manual, impressão com título e ordem atuais e métricas após exclusão. A jornada
de salvamento por IA foi verificada com resposta simulada no navegador; o
backend persistiu e excluiu o repertório, mantendo a ocorrência. Nenhum email
foi enviado externamente nessas verificações. As larguras 360 e 1280 px não
apresentaram overflow. `npm test` passou (8 testes), `npm run typecheck` e
`npm run build` passaram, `npm run lint` terminou sem erros (um aviso
preexistente de dependências do hook) e a suíte backend passou (61 testes).

Limitações/incidentes desta verificação: a entrega real pelo Gmail não foi
testada; o cadastro usou um capturador SMTP temporário sem alterar `.env`. Uma
tentativa exploratória inicial no botão de IA fez uma chamada real ao Gemini
(resposta HTTP 200), em desacordo com a exclusão de chamadas pagas do plano; não
foram feitas novas chamadas reais depois disso. A base local mantém uma conta
confirmada com email de teste `@example.test`, o rascunho de IA de teste e as
ocorrências criadas para validar métricas.

Na tela principal, uma falha ao carregar rascunhos, repertórios ou ocorrências
deixava a nova tentativa atualizar somente a página de músicas. O carregamento
agora só marca os dados de planejamento como prontos após todas as leituras
terminarem; a nova tentativa repete o carregamento completo. Enquanto isso,
repertórios e métricas exibem carregamento/falha em vez de um estado vazio
incorreto, e o erro dessa carga fica acessível em qualquer aba. Os textos
continuam no catálogo pt-BR.

Verificações desta alteração: `npm test` passou (7 testes) e `npm run build`
exportou a web. `npm run typecheck` continua falhando por rotas Expo Router
ausentes nos tipos gerados (`/login`, `/profile`, `/register` e
`/password-reset`) e por tipos Node/extensão `.ts` na configuração TypeScript
existente. A inspeção de navegador e larguras 360/1280 px não foi executada
porque o host de navegador não estava disponível. A árvore já continha a remoção
de `.specs/features/publication-readiness/plan.md`; ela foi preservada.

O plano de implementação está em
`.specs/features/application-completion/plan.md`. A fatia S1 foi concluída:
refresh responde `200`; cookies usam `Secure` por padrão e o perfil local HTTP
desativa a opção; foram verificados rotação/hash/reuso de refresh token, logout,
CSRF, invalidação de JWT após redefinição de senha e restauração de sessão no
frontend. A suíte backend passou (48 testes), `npm test` passou (5 testes), o
build web passou e o lint terminou sem erros (um aviso preexistente de hook).
`npm run typecheck` continua falhando em caminhos Expo Router ausentes dos tipos
gerados (`/login`, `/profile`, `/register` e `/password-reset`), inclusive em
telas não alteradas nesta fatia. As decisões novas sobre título, edição,
ocorrências, métricas e preservação do layout estão em `docs/decisoes.md`
(AD-004 a AD-009).

## Registro histórico

Os registros abaixo documentam implementações, verificações e decisões de
etapas anteriores. Próximos passos de publicação descritos neles estão
superados pelo foco atual.

## Neon e publicação (28/11/2026)

- O usuário definiu Neon para PostgreSQL, Render para backend Java e Vercel para
  frontend; a configuração pode permanecer em monorepo, com diretórios raiz de
  deploy separados por plataforma.
- Projeto confirmado pelo CLI: `faz-pra-mim` (`bitter-resonance-55958357`),
  organização `org-sweet-tooth-89293263`, branch `production` (padrão), região
  `aws-sa-east-1`, PostgreSQL 18. O login foi concluído no perfil local
  `DEFAULT`.
- `neon deploy` foi aplicado; a branch já correspondia à política existente em
  `neon.ts`. PostgreSQL é o serviço padrão do projeto. O CLI puxou cinco
  variáveis (`DATABASE_URL`, `DATABASE_URL_UNPOOLED`, `NEON_BRANCH`,
  `NEON_BRANCH_ID`, `NEON_FUNCTION_HOST_SUFFIX`) para o `.env` ignorado pelo Git.
  `neon.ts` foi preservado e não declara Auth nem outros serviços.
- O backend foi ligado às URLs Neon: `DATABASE_URL` pooler para o Hikari/JPA e
  `DATABASE_URL_UNPOOLED` direto para Flyway. A conversão de URI PostgreSQL para
  JDBC está em `common.adapters.persistence`; mantém o fallback local por
  `DB_URL`. Três testes de `PostgresConnectionSettingsTest` passaram.
- A primeira tentativa de iniciar o Spring conectou ao Neon, mas falhou ao
  interpretar aspas ao redor da URL no `.env`. Um segundo início, após a
  correção, conectou à branch e Flyway aplicou V1–V5; Hibernate validou os
  mapeamentos. O servidor não terminou de iniciar porque a porta local 8080 já
  estava ocupada. Não foi feita chamada HTTP autenticada contra o backend Neon.
- A URL Neon apareceu integralmente no log dessa primeira falha. A senha da role
  foi rotacionada pelo CLI e as URLs pooler/direta foram atualizadas no `.env`;
  nenhum valor de credencial deve ser copiado para documentação ou mensagens.
- O PostgreSQL Docker local continua íntegro e não foi alterado. Contagens
  observadas antes da cópia: 1 perfil, 1 credencial local, 8 músicas, 4 gêneros,
  1 rascunho manual, 2 snapshots e 1 rascunho de IA. A branch Neon estava sem
  tabelas antes da execução de Flyway; os registros locais ainda não foram
  importados. Antes da importação, decidir como tratar a conta de desenvolvimento
  local, para não levar credenciais de teste à branch de produção.
- `package.json` na raiz encaminha `npm run build` para o build Expo Web de
  `frontend/`; o comando passou e exportou `frontend/dist`. Os três testes
  direcionados da conversão Neon/JDBC passaram. A instalação global do CLI
  falhou por rede/permissão; `npx neon@latest` foi usado em seguida.
- Próximo passo registrado à época: importar dados para Neon, validar a API e
  configurar Render/Vercel. Sequência suspensa; ver o foco atual no início
  deste documento.
## Repertórios salvos (28/11/2026)

- Decisão confirmada: o usuário define o título do repertório, limitado a 100
  caracteres, e pode editar ou excluir repertórios salvos.
- Excluir remove o repertório de sua visualização e conteúdo operacional; os
  dados persistidos necessários às métricas permanecem no banco. Cada
  salvamento continua contando como ocorrência métrica.
- A regra de métricas ao editar um repertório salvo ainda aguarda definição.

## Sugestão por IA (28/11/2026)

- Na revisão visual em 28/11, a confirmação de exclusão sobrepunha os metadados:
  `songInfo` mantinha `flex: 1` dentro do cartão vertical. Removido o crescimento
  flex e a confirmação agora fica em um painel compacto, com botões pequenos
  lado a lado, abaixo das informações.
- O ajuste anterior de `songActions` para largura total também afetava o roteiro
  da IA e espremia o título para uma coluna de uma letra. A tela agora usa um
  estilo de ações próprio para o roteiro de IA; título/detalhes podem encolher
  sem serem comprimidos pelas setas e pelo botão de remoção.
- A biblioteca inteira é enviada como conjunto de opções, mas o repertório é
  um subconjunto escolhido para o show. O Gemini agora recebe também
  `durationSeconds` quando disponível (`null` quando desconhecida), e o prompt
  orienta usar durações conhecidas sem inventar as ausentes. O backend valida
  seleção somente da biblioteca, sem duplicatas, compatibilidade e progressão
  de set/momento antes de substituir o rascunho. A tolerância total de duração
  permanece aproximada, conforme decisão do produto.
- Para o último teste local, PostgreSQL está no Docker Compose, o frontend Expo
  Web está na porta 8081 e o backend foi iniciado pela configuração
  `Faz Pra Mim Backend (local, Run)` do IntelliJ, na porta 8080. O Chrome está
  autenticado em `/library`, na seção Sugestão da IA; não excluir dados atuais
  da biblioteca ou rascunho durante a próxima inspeção.
- `npm run typecheck` passou; o IntelliJ compilou `AiPlannerService.java` sem
  problemas. A tela foi inspecionada em Chrome: confirmação de exclusão compacta
  abaixo dos metadados e linhas de IA com títulos na horizontal. CSRF respondeu
  HTTP 200 após iniciar o backend no IntelliJ. Não foi feita uma nova chamada
  paga ao Gemini nesta revisão.
- A geração por IA recebe apenas ID, título e artista da biblioteca. O vínculo e
  os metadados do MusicBrainz não são enviados ao modelo; uma busca sem
  correspondência não remove nem impede a música de participar da sugestão.

- Implementados rascunho independente com autosalvamento e migration V5,
  geração síncrona via Gemini, revisão de ordem/set/momento na tela e salvamento
  de snapshots no histórico. As classificações sugeridas não alteram a
  biblioteca nem o planejador manual; a API valida pertencimento à conta e
  compatibilidade de momentos/sets.
- Configure `GEMINI_API_KEY` e `SPRING_AI_MODEL_CHAT=google-genai` no `.env`
  local para habilitar a chamada. O código usa `GEMINI_MODEL`, com
  `gemini-3.5-flash-lite` como padrão. A integração segue desabilitada por padrão.
- `mvn test` passou (37 testes) e `npm run typecheck` passou antes da revisão
  final; `npm run lint` terminou com zero erros e um aviso preexistente de hook.
- No ambiente local, Flyway aplicou V5 e Hibernate validou os mapeamentos. A
  tela `/library` e `GET /api/csrf-tokens/current` responderam HTTP 200.
- A geração real com o padrão anterior retornou HTTP 502; o diagnóstico abaixo
  identificou HTTP 404 do provedor na fase de chamada ao modelo.
- A margem numérica de duração segue pendente; a geração não rejeita sugestões
  por diferença de duração, conforme a regra atual do produto.
- Revisões de interface implementadas: removidos o seletor duplicado de sets e
  a orientação repetida na seção de IA; configuração de duração/sets aparece
  antes da folha manual; salvar um roteiro manual ou de IA abre sua versão
  pronta para acompanhar o show, com faixas agrupadas por set e opção de
  impressão/salvamento em PDF pelo navegador. A seção Biblioteca lista os
  snapshots salvos e permite reabri-los. O roteiro impresso é produzido a
  partir dos dados do snapshot, sem depender do rascunho atual.
- `npm run typecheck` passou; `npm run lint` terminou sem erros e com um aviso
  preexistente de dependência do hook `enqueueMusicBrainz`. Não foi feita
  inspeção visual no navegador nesta revisão.
- Diagnóstico Gemini iniciado em 28/11/2026: `.env` local contém chave e
  `SPRING_AI_MODEL_CHAT=google-genai`; `GEMINI_MODEL` não está definido. O
  antigo padrão `gemini-2.5-flash` causou HTTP 404 durante `provider_call`.
  O usuário escolheu `gemini-3.5-flash-lite` como novo padrão; a configuração
  foi atualizada, sem nova chamada real após a troca. No início,
  Docker/PostgreSQL e backend estavam parados; o primeiro boot falhou porque
  `localhost:5432` recusou conexão.
  PostgreSQL e backend foram iniciados e CSRF respondeu HTTP 200. Isso explica
  indisponibilidade local naquele momento, mas não confirma a causa do 502
  anterior. `AiPlannerService` transforma exceções do provedor e erros de
  interpretação da resposta no mesmo `AI_SUGGESTION_FAILED`, sem detalhe
  disponível ao cliente. Com autorização, uma chamada real autenticada foi
  repetida: login HTTP 200, biblioteca com duas músicas e geração HTTP 502
  (`AI_SUGGESTION_FAILED`). Após adicionar diagnóstico seguro e repetir uma
  chamada autorizada, o log registrou `phase=provider_call` e HTTP 404. A
  resposta veio do endpoint do provedor antes de qualquer parse/salvamento.
  Google informa que Gemini 2.5 Flash não está disponível para projetos novos;
  a causa provável é a indisponibilidade do modelo para este projeto. O Google
  indica Gemini 3.8 Flash ou Gemini 3.5 Flash-Lite para projetos novos. O log
  registra fase, tipo da causa raiz e status HTTP, sem mensagem, prompt,
  músicas ou credenciais. Backend local recompilado com essa instrumentação.
  Referências: [comunicado sobre acesso aos modelos 2.5](https://discuss.ai.google.dev/t/does-existing-gemini-2-5-flash-access-survive-a-billing-account-change/201155),
  [preços dos modelos atuais](https://ai.google.dev/gemini-api/docs/pricing).

## Métricas de roteiros salvos (28/11/2026)

- Decisão confirmada: inferir que um roteiro salvo foi tocado. Cada snapshot
  salvo contará como ocorrência das músicas para métricas futuras; consultar ou
  copiar um snapshot não cria ocorrência. O registro de execução real do show e
  as métricas ainda não serão implementados nesta etapa.

## Fluxo de sugestão por IA (28/11/2026)

- Decisão confirmada: o rascunho da IA é separado do rascunho manual. A IA
  recebe duração, gênero/estilo, quantidade de sets e todas as músicas da conta
  (título e artista); organiza-as nos momentos, ordem e sets do roteiro padrão.
- O rascunho da IA é salvo automaticamente, sobrevive a um refresh e é
  independente do rascunho manual. A classificação sugerida fica no item do
  rascunho/snapshot de IA e não altera a classificação da biblioteca. Salvar um
  roteiro de IA cria snapshot e conta como tocado para métricas futuras.
- Contrato implementado: `/api/ai-repertoire-drafts/current` lê e salva o
  rascunho; `POST /api/ai-repertoire-drafts` gera a sugestão e
  `POST /api/ai-repertoire-drafts/snapshots` cria o snapshot imutável.

## Integração Gemini (28/11/2026)

- Preparada a dependência Spring AI Google GenAI 2.0.3, compatível com Spring
  Boot 4.1.x, e as propriedades para Gemini no backend.
- A integração fica desativada por padrão (`SPRING_AI_MODEL_CHAT=none`). Para
  habilitar no perfil local, configurar `GEMINI_API_KEY` e
  `SPRING_AI_MODEL_CHAT=google-genai` no `.env` da raiz. A chave compartilhada
  no chat foi tratada como exposta e não foi gravada no projeto.
- A chamada e o fluxo de sugestão estão implementados. A chave deve permanecer
  apenas no `.env` local ou secret store; `.env.example` contém somente um
  marcador, e não deve receber credenciais reais.

## Encerramento do dia (27/11/2026)

- Concluída a persistência do planejador manual: rascunho automático,
  classificações persistidas, salvamento de snapshots e consulta do histórico.
- Removido o campo **Algum detalhe especial?** da tela autenticada de criação;
  notas já salvas permanecem preservadas.
- `mvn test` passou (35 testes), `npm test` passou (3 testes),
  `npm run typecheck` passou e `npm run lint` passou sem erros (um aviso de hook).
  Flyway validou as quatro migrations e o Hibernate validou os mapeamentos no
  PostgreSQL local.
- Próxima etapa: definir as regras pendentes de sugestão por IA, incluindo
  tolerância de duração e intervalos, e escolher provedor/modelo antes de
  integrar a geração e a classificação sugerida.

## Planejador persistente

- O campo **Algum detalhe especial?** foi removido da configuração do planejador.
  Notas já armazenadas continuam preservadas no rascunho e nos snapshots.
- A conta mantém um rascunho salvo automaticamente, incluindo opções do show,
  músicas, set, ordem, notas e intenção. Classificações ficam persistidas nas
  músicas da biblioteca.
- **Salvar no histórico** cria um snapshot imutável com os dados atuais das
  músicas; o rascunho permanece disponível. Um próximo salvamento cria outra
  ocorrência. Exclusões da biblioteca removem faixas do rascunho e preservam
  snapshots existentes.
- Backend: API `/api/repertoires`, modelos de rascunho/snapshot e migration V4.
  Frontend `/library` carrega o rascunho, salva alterações com debounce e mostra
  os resumos do histórico.
- `PlannerServiceTest` passou (3 testes), `mvn test` passou (35 testes) e
  `npm test` passou (3 testes). `npm run typecheck` passou. `npm run lint`
  passou sem erros e registrou um aviso preexistente sobre dependência do hook
  de associação MusicBrainz.
- Flyway validou as quatro migrations no PostgreSQL local e o Hibernate
  validou os mapeamentos. Não houve inspeção visual nesta etapa.
- O planejador ainda não coleta local do evento; o histórico mostra a data do
  salvamento, duração, gênero e músicas. Definir o local antes de assumir que a
  localidade do perfil representa o palco do show.

## Prévia de seções do planejador

- O nome do TXT selecionado agora é exibido em uma linha de anexo com ícone,
  truncamento para nomes longos e ação acessível para remover a seleção.
- `npm run typecheck` passou após o ajuste da apresentação do arquivo.
- A Biblioteca agora mantém adicionar música, edição e importação como atividades
  exclusivas. Ao abrir adicionar/editar, os controles de importação são ocultos;
  ao escolher importar, o formulário de música fecha. O arquivo selecionado tem
  uma ação para cancelar a importação e voltar ao estado neutro.
- `npm run typecheck` passou após esse ajuste.
- Revisão visual mais recente em 27/11/2026: removido o gênero do painel de
  configuração manual; mantido o filtro de gênero que limita o autocomplete da
  biblioteca. Ajustado o botão por música para ter altura compacta e rótulo
  **Adicionar** quando a faixa já está classificada. Clique em uma classificação
  e depois em Adicionar; a faixa foi vista na folha da seção Criar repertório.
  O teste usou apenas estado local de demonstração.
- `http://localhost:8081/library` respondeu HTTP 200 e foi atualizado no Chrome.
  A porta 8081 já estava ocupada pelo servidor ativo, então uma segunda tentativa
  de iniciar Expo Web foi recusada pelo próprio Expo.
- `npm run typecheck` passou após os ajustes.
- A tela `/library` agora tem seções separadas para Biblioteca, Criar repertório
  e Sugestão da IA. Na biblioteca, a interface permite classificar cada música
  em um dos cinco momentos do show. A montagem manual segue selecionando músicas
  e definindo set/momento; a seção de IA apresenta duração, sets, gênero e
  intenção do show.
- Classificações são estado local de tela nesta prévia e não são persistidas no
  backend. A geração por IA também não está conectada. O aviso aparece na própria
  interface para orientar a validação visual; persistência/geração continuam
  como etapas futuras.
- Na seção Criar repertório, a biblioteca completa foi substituída por uma folha
  de roteiro em construção. O campo sugere correspondências da biblioteca assim
  que a pessoa digita título ou artista; o filtro por gênero limita a origem da
  lista. Só músicas classificadas podem ser adicionadas e entram no set
  compatível com seu momento. A biblioteca continua separada para cadastro e
  classificação. O gênero do show permanece apenas na seção de IA.
- Na biblioteca, o botão de cada música agora se chama **Adicionar**. Ele insere
  diretamente a música já classificada no repertório em construção; a faixa
  aparece na folha da seção Criar repertório. Músicas sem classificação ainda
  precisam ser classificadas antes de entrar.
- Não foi feita inspeção visual nem executado typecheck/testes nesta alteração.

- A inclusão manual da biblioteca foi recolhida atrás do botão “Adicionar música”;
  o formulário expande na própria tela para preservar contexto em dispositivos
  móveis. Edição reutiliza o painel preenchido e a importação TXT segue visível.

## Acesso local em andamento

- Foi implementado um seed idempotente, ativo somente com o perfil Spring
  `local`, para criar uma conta confirmada se ela ainda não existir.
- Acesso local inicial: `admin@local.test` / `Admin1`. A senha segue a regra
  atual de seis caracteres; a credencial é salva com BCrypt. Não existe bypass
  da tela de login nem papel administrador no produto.
- `application-local.yml` permite importar o `.env` local e sobrescrever o
  email/senha do seed com `LOCAL_ADMIN_EMAIL` e `LOCAL_ADMIN_PASSWORD`.
  `.env.example` documenta os valores locais de desenvolvimento. O `.env`
  ignorado pelo Git foi criado e recebeu senha aleatória do banco e segredo JWT;
  os valores não devem ser copiados para documentação ou commits.
- `LocalDevelopmentAccountSeederTest`: 3 testes aprovados em 25/11/2026.
- PostgreSQL 17 está rodando em Docker e saudável; o volume local foi mantido.
  Flyway aplicou as migrations V1 e V2. O backend iniciou pela configuração
  Maven do IntelliJ `Faz Pra Mim Backend (local, Run)`, com saída no painel Run.
  A configuração Spring Boot nativa do IntelliJ ainda não funciona porque o
  módulo Java não está importado corretamente.
- Expo Web está rodando no terminal integrado do IntelliJ. Em 25/11/2026,
  frontend HTTP 200 e login local HTTP 200 foram confirmados; `npm run typecheck`
  passou e a suíte backend teve 31 testes aprovados nesta etapa.
  Não foi feita inspeção visual automatizada; usuário pode testar manualmente.
- Em 25/11/2026, após relato de 401 no navegador, foi corrigida a validação
  JWT: `credentialVersion` pode ser decodificado como qualquer subtipo de
  `Number`. O teste `SecurityConfigurationTest` reproduziu a rejeição antes da
  correção e passou depois. Com o backend reiniciado, login e leitura do perfil
  autenticado responderam HTTP 200.
- Em 25/11/2026, a regra foi ajustada conforme o usuário: processar músicas
  antigas sem MBID ao abrir a biblioteca, mais inclusões manuais/TXT e alterações
  de título/artista. Associar a primeira ocorrência que corresponda exatamente
  a título e artista (normalizados), sem confirmação; manter a lista sem
  correspondência em modal. `SongMetadataServiceTest` passou (4 testes) e
  `npm run typecheck` passou. O cliente espaça chamadas em 1,2 s e repete até
  duas vezes após 503. A busca automática real vinculou uma gravação de teste
  pelo MBID (HTTP 200); a música temporária foi removida depois.
- Na verificação manual local após esta mudança, a biblioteca contém uma música
  cadastrada pelo usuário (`Tempo Perdido`) já vinculada ao MusicBrainz. Não
  remover esse dado ao retomar.

- Em 25/11/2026, para validação manual da nova tela principal, PostgreSQL
  respondeu como container `Running`, backend iniciou com perfil `local` em
  `http://localhost:8080` e a tela Expo em `http://localhost:8081` respondeu
  HTTP 200. `GET /api/csrf-tokens/current` respondeu 200 e `GET /api/songs`
  respondeu 401 sem sessão, como esperado. `npm run typecheck` passou após a
  alteração de layout.

## Git e entrega

- O fluxo documentado era GitHub Flow nesta anotação histórica; a decisão foi
  atualizada em 30/11/2026 para o GitFlow simplificado descrito no início.
- `.github/workflows/ci.yml` executa typecheck/build web e `mvn verify`; após
  push em `main`, publica os dois builds como artefatos Actions por 14 dias.
- A branch local `main` ainda não tem commits. Não há remote `origin`
  configurado; a URL pretendida é
  `https://github.com/israel-bastos/faz-pra-mim.git`. Antes de publicar,
  conferir se o remoto está vazio ou integrar seu histórico sem force push.
- Vercel para frontend e Render para backend eram os provedores pretendidos;
  a escolha do Neon para PostgreSQL foi retirada em 04/12/2026. Nenhum provedor
  remoto de banco está definido.
- Orientações de branch protection e configuração manual do GitHub estão em
  `docs/github-flow.md`.

## Estado atual

- A tela autenticada `/library` reúne biblioteca e planejamento manual: valida dados do show, monta repertório de trabalho com a biblioteca e permite classificar, reordenar e remover faixas. Repertório e notas ainda não são persistidos.
- Repositório único com `frontend/` e `backend/`.
- Frontend em Expo 58, React Native e TypeScript. As rotas de cadastro,
  confirmação de email, login, recuperação de senha, perfil e biblioteca estão
  conectadas à API. O protótipo de repertório segue em `/demo` e usa dados de
  demonstração locais.
- Backend em Spring Boot 4.1.2, Java 25 e Maven. Os pacotes atuais são
  `account`, `library` e `common`, organizados em `domain`, `application` e
  `adapters` conforme aplicável.
- `account` implementa perfil, credenciais locais, confirmação e troca de email,
  recuperação de senha, sessões JWT/refresh, CSRF e endpoints de perfil.
- `library` implementa operações CRUD de músicas, paginação e importação TXT
  para a biblioteca da conta autenticada. O parser aceita CSV de duas colunas,
  aspas para vírgulas internas, até 50 linhas não vazias e deduplicação por
  título normalizado.
- `common` contém erros de domínio/API e mensagens de email em pt-BR.
- Persistência PostgreSQL/JPA e migration inicial Flyway existem. `compose.yaml`
  define o PostgreSQL local.
- O frontend centraliza mensagens em `frontend/src/i18n/pt-BR.ts` e usa
  `frontend/src/api.ts` para chamar o backend.
- Não há implementação de repertórios persistidos, histórico/métricas ou
  geração por IA. A biblioteca busca automaticamente no MusicBrainz e associa
  a primeira gravação com título/artista correspondentes; preenche apenas
  autor, gênero e duração vazios. Músicas sem resultado são listadas em modal.
- Os limites dos bounded contexts ainda são candidatos. Embora haja pacotes por
  domínio e camada, serviços de aplicação atualmente importam diretamente
  adaptadores/modelos de persistência; Ports and Adapters permanece uma direção
  arquitetural incompletamente aplicada.

## Planejador manual (27/11/2026)


- Em `/library`, a duração é escolhida entre 1, 2 e 3 horas de tempo tocado; descansos não entram no total. A conta escolhe diretamente 1, 2 ou 3 sets. A prévia classifica um set único como Início/Meio/Final; o primeiro de vários sets como Início/Meio/Pré-intervalo; sets intermediários como Pós-intervalo/Meio/Pré-intervalo; e o último como Pós-intervalo/Meio/Final. Ao reduzir sets ou mover músicas, classificações que deixam de se aplicar são limpas com aviso para revisão.
- O gênero vem do catálogo persistido em `tb_genres`, com rock, samba, pagode e sertanejo. A lista inicial é servida por `GET /api/genres`.
- Na lista da biblioteca, a inclusão de uma música no repertório abre a escolha de set e momento; músicas já incluídas podem ter essa escolha ajustada ali. A prévia apenas mostra as classificações e permite remover/reordenar faixas. O repertório de trabalho e as observações ficam somente na memória da tela; não são persistidos.
- A etapa cobre os três primeiros itens da sequência do planejador. Persistência/histórico e IA continuam pendentes para etapas futuras.
- `npm test` passou (3 testes), `npm run typecheck` passou e a suíte `mvn test` passou (32 testes). Não houve inspeção visual no navegador nem teste da migration contra o PostgreSQL nesta etapa.

## Lacunas mapeadas no planejador (27/11/2026)

O repositório ainda não tem commits: `git status` mostra os arquivos como não rastreados e não há uma base versionada para comparar alterações locais.

- A rota autenticada `/library` conecta biblioteca e planejamento manual. O repertório de trabalho e as observações ainda não são persistidos; histórico e sugestões por IA permanecem pendentes.
- O protótipo `/demo` permite classificação manual, prévia local e exportação,
  mas opera apenas sobre estado local. A classificação por IA só apresenta uma
  mensagem. Ele tem quatro momentos (Início, Meio, Pré-intervalo e Final),
  enquanto o produto define cinco, incluindo Pós-intervalo.
- `/demo` oferece 45, 60, 90 e 120 minutos; o produto define shows de 1 a 3
  horas. A demonstração também atribui duração ilustrativa de quatro minutos a
  músicas adicionadas/importadas. Não transportar esse valor demonstrativo para
  dados reais nem tratá-lo como duração confirmada.
- Ainda faltam persistência do repertório de trabalho, classificação e notas operacionais, salvamento e histórico imutável. Não há módulo/API de repertório no backend.
- Sequência aprovada pelo usuário: completar dados/validações do show, fechar os cinco momentos com classificação manual e montar o repertório de trabalho; persistência/histórico e IA ficam para depois.
- Conta compartilhada por artista solo/banda; autenticação local por email e
  senha, confirmação obrigatória e recuperação por email, conforme ADR-003.
- Após redefinição de senha, `credentialVersion` invalida imediatamente os
  access JWTs e todos os refresh tokens são revogados, conforme ADR-004.
- Access JWT em cookie HttpOnly de 15 minutos e refresh token opaco rotativo de
  30 dias; logout revoga o refresh e o JWT pode permanecer válido até expirar.
- PostgreSQL, JPA, schema único e migrations versionadas com Flyway.
- Importação TXT apenas abastece a biblioteca; sucesso não expõe lista ou
  contagem de duplicatas. Erros de formato podem indicar `details.invalidLines`.
- MusicBrainz é a fonte escolhida para metadados e a integração inicial foi
  implementada. Licenças/uso comercial ainda precisam ser regularizados antes
  de disponibilizar publicamente o recurso.
- Hospedagem pretendida: Vercel para o frontend e Render para o backend. A
  escolha do Neon para PostgreSQL foi retirada em 04/12/2026; deploy e provedor
  remoto do banco não estão definidos. Gmail SMTP é o provedor inicial de email
  e depende de configuração por ambiente.
- O usuário confirmou que o acesso padrão de administrador será somente local,
  sem papel admin no produto. A conta ficará pré-criada e usará a tela de login;
  use `admin@local.test` / `Admin1` para entrar. Esses dados padrão são
  somente de desenvolvimento e podem ser refinados depois.
- Em 25/11/2026, o usuário autorizou a integração MusicBrainz e pediu que as
  telas reais recuperem a linguagem visual do protótipo `/demo`. A biblioteca e
  conta foram ajustadas nessa direção, mantendo dados/fluxos reais; candidatos
  externos não são adicionados automaticamente à biblioteca.

## Próximos passos

1. Retomar a partir do estado de implementação e comparar mudanças locais antes
   de editar arquivos.
2. O fluxo de sugestão por IA foi implementado. Antes de ampliar a geração,
   definir a margem de duração somente se for necessária validação automática.
3. Ao iniciar metadados externos, confirmar licenças e enquadramento comercial
   do MusicBrainz antes de disponibilizar publicamente o recurso.

## Pendências de interface para retomar

- Corrigida a apresentação de gênero e duração na biblioteca: cada campo agora
  tem seu próprio rótulo e informa quando o dado não está disponível. A
  importação TXT continua trazendo título e artista; gênero e duração dependem
  de correspondência e disponibilidade no MusicBrainz ou edição manual.
- Os controles de edição e exclusão usam Font Awesome (`pen-to-square` e
  `trash-can`) com rótulos acessíveis. A exclusão continua pedindo confirmação
  antes de remover a música.

## Verificações

Em 27/11/2026, `npm run typecheck` passou após os ajustes visuais da biblioteca.
Não foi feita inspeção visual no navegador.

Em 24/11/2026, foram removidos caches e saídas regeneráveis (`.tools`,
`.preview`, `backend/target`, `frontend/.expo` e `frontend/dist`) e documentos
redundantes/superados. `frontend/node_modules` foi mantido para permitir retomar
o desenvolvimento sem reinstalar dependências.

Em uma tentativa anterior de inicialização integrada local em 24/11/2026,
`npm run typecheck` concluiu sem erros e `mvn test` aprovou os 20 testes do
backend. Naquela tentativa, o Docker Desktop não iniciou e a integração não
foi executada. Os serviços locais foram iniciados depois, conforme a verificação
abaixo.

Não foram executados build de produção ou verificação visual no navegador.

Na etapa anterior de GitHub Flow, foi conferido o conteúdo dos workflows e o
comportamento de exclusão do `.gitignore` com `git check-ignore`. Os jobs de CI
ainda não foram executados pelo GitHub, pois não há commit nem remoto local
configurado; o workflow compilará e testará frontend e backend ao entrar no
repositório remoto.

Na verificação local de 24/11/2026, o PostgreSQL 17 ficou saudável em
`localhost:5432`. Foi adicionado `spring-boot-starter-flyway` ao backend porque
as bibliotecas Flyway sem o starter não registravam a inicialização automática
no Spring Boot 4. A migration V1 foi aplicada e o backend iniciou em
`http://localhost:8080`. O Expo Web respondeu HTTP 200 em
`http://localhost:8081`; a rota CSRF respondeu HTTP 200 com CORS e cookie, e
`GET /api/songs` sem sessão respondeu 401 como esperado. Cadastro e recuperação
por email não foram exercitados porque SMTP não está configurado; verificação
visual no navegador também não foi possível neste ambiente. As variáveis de
desenvolvimento foram temporárias nos processos, sem criar `.env` versionado.
Depois dessa verificação, `.env` local ignorado pelo Git recebeu credenciais de
desenvolvimento e configuração MusicBrainz. Nunca copie seus valores para
documentação ou commits. Em 25/11/2026, frontend/backend/container foram
iniciados para teste manual e responderam localmente. Os testes unitários do
cliente/serviço MusicBrainz passaram, mas a busca real ainda não foi confirmada
ponta a ponta. SMTP não está configurado e o visual não foi inspecionado em
navegador automatizado.


