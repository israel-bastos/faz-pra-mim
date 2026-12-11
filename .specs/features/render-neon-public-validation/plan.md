# Hospedagem pública de validação com Render e Neon

**Status**: S1 e S2 concluídos em 10/12/2026. S3–S7 continuam aguardando autorização própria.

**Approved**: 2026-12-10 - user: "Implementa o S2 e não esquece de mudar o nome do banco para production como combinamos."

> O usuário escolheu Render para hospedar frontend e backend em serviços Docker e Neon para PostgreSQL, com serviços separados de QA e validação pública. O fluxo de branches passa por uma branch de teste por feature baseada em `develop`, QA no Render, PR para `develop` e promoção de `develop` para `main`. GitHub Actions aciona deploy no Render somente após os checks correspondentes. Executar cada etapa somente após aprovação explícita do plano. Usar tlc-implement e TDD nas mudanças de aplicação.

## Problem

A aplicação ainda não tem um endereço público independente do computador local. O usuário prevê no máximo 200 acessos por mês e quer validar publicamente antes de assumir gastos; a estimativa AWS anterior não cabe no orçamento. A aplicação precisa manter PostgreSQL, mas a jornada pública inicial funciona sem login e mantém músicas e repertório somente na memória da página.

O resultado esperado é o Faz Pra Mim disponível em HTTPS para validação pública, com frontend e backend em containers e PostgreSQL remoto, tentando manter o custo em zero dentro das franquias gratuitas.

Render documenta que o plano gratuito é para testes/hobby e não é recomendado para aplicações de produção. As limitações de suspensão, cotas, disponibilidade e egress serão aceitas somente para esta validação pública.

Na consulta de 10/12/2026, Render informa 750 horas gratuitas por workspace/mês,
compartilhadas entre serviços; um web service gratuito dorme após 15 minutos sem
tráfego e leva cerca de um minuto para acordar. Exceder banda pode suspender os
serviços sem método de pagamento; builds podem parar ao atingir a cota ou o
limite de gastos. Neon Free informa 100 CU-h/mês por projeto, 1 GB de banco e
5 GB de egress; compute pausa após cinco minutos sem consulta e volta ao receber
tráfego. Esses limites serão verificados novamente antes da criação.

## Shape

Reutilizar Next.js, Spring Boot, Spring Security, PostgreSQL/JPA, Flyway e os adaptadores MusicBrainz/Gemini atuais; regras de negócio continuam no backend e são exercitáveis nos testes existentes.

1. O navegador acessa o serviço web `frontend` (door 1), criado a partir do Dockerfile do repositório e hospedado pelo Render.
2. O Next.js em `frontend` (exists) entrega a interface e encaminha `/api/*` ao serviço `backend` (door 2), mantendo a origem pública única para cookies e CSRF.
3. O serviço `backend` (exists) executa Spring Boot em container, recebe as requisições encaminhadas, aplica Spring Security e chama os casos de uso existentes.
4. Branches de trabalho locais `feature-*` usam PostgreSQL local com dados fictícios. Quando a mudança estiver pronta para revisão, a branch `feature-*-test` (door 3), criada de `develop`, é publicada no Render QA por GitHub Actions e revisada antes da PR para `develop`.
5. JDBC/JPA do backend QA (exists) acessa a branch Neon fixa `qa` (door 4), compartilhada por features e atualizada com um snapshot D-1 de production contendo dados reais; JDBC/JPA público acessa a branch Neon `production` (door 5). Os ambientes permanecem isolados para gravações.
6. O GitHub Actions (door 6) executa os checks em PRs para `develop` e `main`; depois do merge em `main`, dispara deploy de produção via Deploy Hooks do Render.
7. Os adaptadores do backend (exists) chamam MusicBrainz; Gemini permanece desabilitado publicamente enquanto seus limites não forem aprovados.
8. Logs e métricas nativos do Render (door 7) apoiam a validação e a revisão mensal das cotas; não se instala CloudWatch, Prometheus ou Grafana nesta etapa.

```mermaid
flowchart LR
    U["Navegador (exists)"] -->|"1. HTTPS em onrender.com"| F["frontend (exists) / Render público (door 1)"]
    F -->|"2. /api/*, mesma origem pública"| B["backend (exists) / Render público (door 2)"]
    G["GitHub Actions (door 6)"] -->|"4. commit feature-*-test"| QT["Render QA frontend (door 3)"]
    QT -->|"2. /api/*"| QB["backend QA (door 3)"]
    QB -->|"5. JDBC seguro QA"| QN["Neon QA isolado (door 4)"]
    B -->|"5. JDBC seguro"| N["Neon validação (door 5)"]
    B -->|"7. consultas externas"| X["MusicBrainz (exists)"]
    G -->|"6. deploy após merge em main"| F
    F -.->|"8. telemetria da plataforma"| R["Render logs e métricas"]
    B -.->|"8. telemetria da plataforma"| R
```

Cada ambiente Render tem um serviço frontend e um backend, unidades de execução dos projetos atuais, não novos serviços de domínio. O ambiente QA recebe commits das branches temporárias `feature-*-test`, criadas a partir de `develop`, para validação manual pelo QA. Após aprovação, uma PR leva a branch de teste a `develop`; outra PR promove `develop` a `main`. GitHub Actions executa checks em PRs para `develop` e `main`; após merge em `main`, aciona os deploy hooks de produção. O deploy para QA também é disparado pelo Actions para a versão destinada à revisão. Render constrói as imagens a partir dos Dockerfiles no repositório (`runtime: docker`); não será necessário manter registry de imagens. Cada serviço usa URL `onrender.com`, sem domínio próprio. `autoDeploy` fica desligado para que somente Actions acione deploys. Não criar Blueprint.

**Changes underneath**

| Front | What changes |
| --- | --- |
| Domínio | Nenhuma regra de música, repertório ou conta muda |
| Execução | Criar Dockerfile frontend; ajustar/provar Dockerfiles, porta `PORT`, health checks, memória, encerramento e proxy da API nos ambientes QA e validação |
| Persistência | Reutilizar o projeto Neon exclusivo com branches `qa` e `production`, database `production` e schema via Flyway. Desenvolvimento usa PostgreSQL local fictício; QA usa snapshot D-1 real de production, sem copiar dados locais fictícios |
| Leitores | Rotas e contratos atuais permanecem; visitante não ganha persistência por causa do banco remoto |
| Segredos | Credenciais JDBC, Gemini e SMTP somente no backend; nenhum segredo em `NEXT_PUBLIC_*`, argumentos de build ou imagem final |
| Operação | Plano gratuito, deploys disparados por GitHub Actions, monitoramento das cotas dos dois ambientes e procedimento de interrupção/revisão |

```mermaid
erDiagram
    ACCOUNT_PROFILE ||--|| LOCAL_CREDENTIAL : possui
    ACCOUNT_PROFILE ||--o{ SONG : prepara
    ACCOUNT_PROFILE ||--o{ REPERTOIRE_DRAFT : mantem
    ACCOUNT_PROFILE ||--o{ SAVED_REPERTOIRE : salva
    ACCOUNT_PROFILE ||--o{ REPERTOIRE_OCCURRENCE : registra
    GENRE ||--o{ REPERTOIRE_DRAFT : orienta
```

New: nenhuma entidade. O diagrama mostra entidades existentes, não novas relações ou foreign keys. A validação anônima não grava contas, músicas ou repertórios; o Neon existente foi preparado via Flyway nas branches `qa` e `production`.

## Surface

| Route | In | Out | Status | Who |
| --- | --- | --- | --- | --- |
| `GET /` | Nenhum | Jornada pública atual | `200`; estados atuais | anyone |
| `/api/*` | Requisição HTTP encaminhada, cookies e CSRF quando aplicáveis | Resposta atual do Spring | `2xx`, `4xx`, `5xx`; `401`/`403` quando acesso não é autorizado | anyone; operações protegidas exigem a conta autenticada |

None - nenhum contrato de produto ou endpoint é alterado pelo plano de hospedagem.

## Landing

| One-way door | Literal shape | Alternative rejected |
| --- | --- | --- |
| Região Render e Neon | Render fica em Virginia. Reutilizar o projeto Neon `faz-pra-mim` existente em `aws-sa-east-1`, conforme confirmação do usuário em 10/12/2026; serviços conversam pela rede pública com TLS. Neon não permite mudar a região de um projeto existente; outra região exigiria projeto novo e migração de configuração/dados. | O usuário escolheu preservar o projeto existente em São Paulo. A maior distância entre serviços é aceita nesta validação. |
| Projeto, branches e database Neon | Reutilizar o projeto exclusivo existente no plano Free; manter branches `production` e `qa`, ambas com database `production`. | Evita duplicar o projeto já dedicado ao Faz Pra Mim. As branches isolam escritas e compartilham as cotas do projeto. |
| Isolamento QA/validação | QA e validação pública usam branches Neon distintas. A branch QA fixa recebe um snapshot D-1 de production com dados reais do produto; a branch pública continua separada. | QA consegue testar com dados recentes sem escrever em production. A rotina de cópia e o tratamento de tabelas sensíveis precisam ser definidos antes da ativação (ADR-009). |
| Promoção e deploy | Branches `feature-*-test` recebem versão para QA; após aprovação, PR para `develop`; PR de promoção `develop` para `main`; deploy público só após checks aprovados e merge em `main`. | Deploy direto antes da promoção pode expor uma versão ainda não integrada/aprovada. |

- Nenhuma outra mudança de domínio, contrato ou estrutura persistida é parte do plano.

## Criteria

### S1: Containers prontos e comprovados localmente (P1)

As imagens do frontend e backend iniciam localmente com os mesmos contratos esperados no Render.

**Acceptance Criteria**

1. WHEN o operador constrói as imagens THEN os Dockerfiles SHALL produzir uma imagem executável por serviço usando somente arquivos necessários do repositório.
2. WHEN qualquer container inicia THEN o serviço SHALL escutar em `0.0.0.0:$PORT` e expor uma verificação de saúde adequada para o Render.
3. WHEN o frontend chama `/api/*` THEN Next.js SHALL encaminhar método, corpo, cookies e cabeçalhos CSRF ao backend sem executar regra de domínio nem armazenar respostas autenticadas em cache.
4. IF o backend excede a memória disponível no plano gratuito THEN a etapa SHALL parar para revisão; não SHALL elevar para plano pago sem aprovação do usuário.
5. IF um segredo está disponível no build ou frontend THEN a configuração SHALL ser corrigida para manter o segredo apenas no ambiente de execução do backend.

**S1 local validation**: frontend responde em `/` na porta `PORT` e o serviço backend responde em `/api/genres` na porta `PORT`; o segundo endpoint valida também acesso ao banco. O navegador usa `/api/*` na mesma origem e o Next encaminha método, query, corpo, cookies e `X-XSRF-TOKEN` sem cache. `BACKEND_URL` é variável somente do servidor Next; segredos permanecem apenas nas variáveis de execução do backend.

### S2: Neon isolado, custo e região conferidos (P1)

O projeto Neon exclusivo já existente é preparado para QA e validação pública sem importar dados locais de teste. A database PostgreSQL na branch `production` passa a se chamar `production`.

**Acceptance Criteria**

6. WHEN Neon é preparado inicialmente em S2 THEN SHALL reutilizar o projeto exclusivo `faz-pra-mim`, branches fixas `qa` e `production` e database `production`; nenhum dado local fictício SHALL ser importado. O estado inicial registrado em S2 continha apenas os seis gêneros; depois, os dados de QA SHALL seguir a política D-1 de production definida em AD-024, mantendo gravações isoladas.
7. WHEN o projeto Neon é preparado THEN SHALL permanecer no plano gratuito, usar PostgreSQL com SSL na região `aws-sa-east-1` e registrar nome, plano, região e cotas, nunca connection strings ou segredos. O usuário aceitou manter São Paulo mesmo com os serviços Render em Virginia; as conexões entre regiões usam a rede pública com TLS.
8. WHEN Flyway executa migrations no setup inicial THEN SHALL criar o schema V8 e o catálogo `MPB`, `Pagode`, `Pop Rock`, `Rock`, `Samba` e `Sertanejo`; a limpeza S2 removeu os outros registros preexistentes e preservou o histórico técnico. As cópias QA posteriores seguem AD-024 e trazem os dados reais de production do dia anterior.
9. WHEN a aplicação conecta ao Neon THEN SHALL usar conexão agrupada para o datasource e conexão direta para Flyway quando a configuração do driver exigir sessão contínua.
10. IF a região do projeto Neon diferir da região Virginia do Render THEN SHALL seguir somente após decisão explícita do usuário. Em 10/12/2026, o usuário confirmou: “Mantenha SP então.”; reutilizar o projeto existente em São Paulo e aceitar a latência entre regiões.

**S2 concluído em 10/12/2026**: branches `production` e `qa` prontas; ambas usam a database `production`, Flyway V8 e somente os seis gêneros autorizados nas tabelas de produto. A inspeção JDBC confirmou zero registros nas demais tabelas de produto e preservação do histórico Flyway. Evidências em `checks.md`.

### S3: Ambiente Render de QA separado (P1)

Um frontend e um backend de QA ficam disponíveis em URLs separadas do ambiente público e recebem a versão da branch `feature-*-test` destinada à revisão manual.

Em 11/12/2026, o usuário aprovou validar a S3 com a branch Neon `qa`
atual. O mecanismo e a política do snapshot D-1 serão definidos em etapa
separada, conforme ADR-009.

**Acceptance Criteria**

11. WHEN o ambiente QA é criado THEN SHALL ter serviços Render frontend e backend separados dos serviços públicos, ambos construídos dos Dockerfiles versionados, na mesma região Virginia e com `autoDeploy=no`.
12. WHEN um commit é enviado para a branch `feature-*-test` THEN GitHub Actions SHALL acionar os Deploy Hooks do ambiente QA para aquele commit; SHALL manter os hooks em GitHub Actions Secrets.
13. WHEN o frontend QA chama `/api/*` THEN SHALL encaminhar cookies, cabeçalhos CSRF, método e corpo ao backend QA, sem encaminhar chamadas para o backend público.
14. WHEN o ambiente QA executa uma versão de teste THEN SHALL usar a branch Neon fixa `qa`, distinta da branch `production` e compartilhada entre features. A atualização com snapshot D-1 fica para a etapa separada acordada em 11/12/2026.
15. WHEN QA revisa a feature THEN SHALL acessar uma URL `onrender.com` de QA distinta da URL pública.
16. WHILE uma feature está em revisão QA, WHEN outra versão `*-test` é enviada THEN o ambiente QA SHALL processar uma versão por vez; o QA SHALL identificar qual commit está publicado antes de revisar.

### S4: Fluxo GitHub Actions valida e promove a versão (P1)

Checks protegem a PR para `develop`; somente a promoção aprovada de `develop` para `main` dispara produção.

**Acceptance Criteria**

17. WHEN uma PR de `feature-*-test` para `develop` é aberta ou atualizada THEN SHALL executar frontend typecheck, testes, lint e build, além de `mvn verify` no backend.
18. IF algum check obrigatório falha THEN a PR para `develop` ou `main` SHALL permanecer sem merge até o check passar ou a alteração ser corrigida.
19. WHEN os checks reportam resultado THEN as regras do GitHub SHALL exigir os checks frontend e backend antes de permitir merge em `develop` e `main`.

### S5: Serviços Render públicos para validação (P1)

Next.js e Spring Boot ficam disponíveis por HTTPS em dois serviços, ligados por proxy da API na origem do frontend.

**Acceptance Criteria**

20. WHEN os serviços públicos são criados THEN SHALL usar `runtime: docker`, Dockerfiles do repositório, plano gratuito e `autoDeploy=no`, sem registry adicional ou Blueprint.
21. WHEN uma pessoa abre a URL pública `onrender.com` do frontend THEN SHALL receber HTTPS e a jornada pública existente.
22. WHEN a PR `develop` para `main` é mesclada e os checks para `main` passam THEN GitHub Actions SHALL chamar os dois Deploy Hooks de produção para o commit integrado.
23. WHEN o workflow chama os Deploy Hooks THEN URLs secretas SHALL vir de GitHub Actions Secrets e nunca do repositório ou de artefatos.
24. WHEN o frontend encaminha uma requisição para `/api/*` THEN SHALL preservar cookies, `SameSite=Lax`, `Secure` em HTTPS e o ciclo de CSRF atual, sem enfraquecer Spring Security.
25. WHEN o backend recebe chamadas da API THEN SHALL manter autorização por recurso e escopo de conta; nenhuma regra confiará em identificadores enviados pelo cliente.
26. WHEN serviços são configurados THEN variáveis com credenciais de banco, Gemini ou SMTP SHALL permanecer no backend e fora do código, frontend, argumentos de build e logs.
27. WHEN Render cria o endereço dos serviços THEN SHALL usar os subdomínios padrão `onrender.com`; domínio próprio permanece fora desta etapa.

### S6: Jornada pública e limites de integrações validados (P1)

A jornada de visitante é revisada pelo endereço publicado, inclusive após períodos ociosos.

**Acceptance Criteria**

26. WHEN uma pessoa usa o fluxo anônimo THEN músicas, repertório, importação, associação e impressão SHALL manter o comportamento atual e continuar sem persistência após recarregar a página.
27. WHEN um serviço gratuito fica 15 minutos sem tráfego THEN o primeiro acesso subsequente SHALL recuperar a aplicação em até 120 segundos ou a publicação SHALL permanecer bloqueada para revisão de cold start.
28. WHEN o backend consulta MusicBrainz THEN SHALL respeitar o intervalo e a fila já existentes e SHALL ser verificado para suspensão por tráfego externo excessivo.
29. IF limites de custo e frequência do Gemini não estiverem aprovados THEN a IA pública SHALL permanecer indisponível até existir um limite de uso implementado e revisado.
30. IF um fluxo de conta exigir email THEN SHALL permanecer fora da jornada de validação enquanto Gmail SMTP estiver indisponível no plano gratuito; não SHALL fingir que email foi enviado.
31. WHEN testes de fumaça percorrem a jornada THEN SHALL verificar layout móvel, endpoint CSRF, API, importação, busca, erro de provedor e impressão usando a base QA D-1 quando disponível; não SHALL expor segredos nem inserir dados pessoais fictícios nos bancos remotos, e as gravações de QA SHALL permanecer isoladas de production.

### S7: Uso e decisão de abertura revisados (P1)

O usuário consegue acompanhar se as cotas gratuitas sustentam até 200 acessos mensais sem autorizar cobrança.

**Acceptance Criteria**

32. WHEN a conta Render é preparada THEN SHALL conferir a cota compartilhada pelos serviços de QA e públicos, configurar limite de gastos zero quando disponível, confirmar se já existe método de pagamento e evitar plano pago ou excedente faturável.
33. WHEN o mês de validação termina THEN SHALL comparar acessos reais, horas de instância, tráfego, minutos de build e limites de cada Neon com as franquias vigentes antes de decidir continuar.
34. IF uma cota gratuita for atingida THEN SHALL aceitar suspensão do serviço/banco até reinício da franquia ou aprovação explícita de outra opção; não SHALL fazer upgrade automático.
35. WHEN o usuário interrompe a validação THEN SHALL suspender os serviços Render, preservando as bases Neon até decisão explícita sobre os dados.
36. WHEN a validação pública é aberta THEN SHALL estar claro que os ambientes gratuitos podem dormir, reiniciar ou ficar suspensos e não oferecem garantia de disponibilidade para produção.

## Out of scope

| Excluded | Why |
| --- | --- |
| AWS e créditos AWS | O usuário pediu para recriar o plano AWS somente se voltar a avaliar essa opção. |
| RDS ou PostgreSQL hospedado pelo Render | O usuário escolheu Neon para o banco. |
| Domínio próprio | Ainda não escolhido; usar URL Render. |
| Persistência de biblioteca/repertório anônimos | AD-015 mantém o primeiro fluxo apenas em memória; hospedagem não muda produto. |
| IA Gemini pública sem limite | Orçamento e limites continuam indefinidos; não expor consumo imprevisível. |
| Cadastro/login e email de conta no plano gratuito | Jornada pública atual é anônima; Render Free bloqueia SMTP nas portas comuns. |
| Render Blueprint e previews automáticos por PR | O fluxo pedido usa serviços QA fixos e Deploy Hooks disparados pelo GitHub Actions; Blueprints e previews por PR não foram escolhidos. |
| CloudWatch, Prometheus/Grafana | A telemetria nativa do Render é suficiente para a validação inicial. |
| Expansão pública em escala/comercial e SLO de produção | Plano gratuito é para validação, tem suspensão/cold start e sem garantia de produção. |

## Assumptions

| Assumption | Chosen default | Rationale | Confirmed? |
| --- | --- | --- | --- |
| Volume e objetivo | Até 200 acessos/mês, público e sem desembolso enquanto validar | Preferências registradas pelo usuário | y |
| Frontend/backend | Dois serviços Render Docker construídos do repositório | Preserva Next.js e Spring Boot; o MCP atual cria serviço Docker a partir de repositório, não serviço de imagem pré-construída | y |
| Região Neon | Reutilizar `faz-pra-mim` em `aws-sa-east-1`, mantendo Render em Virginia; conexão inter-regional usa rede pública com TLS | O usuário confirmou “Mantenha SP então.” após verificarmos a região do projeto existente | y |
| Projeto Neon | Reutilizar o projeto exclusivo Free já existente; branch fixa `production` e branch fixa `qa`; database `production` | Evita duplicação e mantém os ambientes de QA e validação pública em branches isoladas | y |
| Banco de desenvolvimento | PostgreSQL local por branch de trabalho, com dados fictícios | Reduz latência e impede que desenvolvimento dependa ou escreva na base QA | y, AD-024 |
| Dados QA | Snapshot D-1 de production na branch QA compartilhada | QA avalia a mudança com dados reais recentes sem conexão direta a production | y, mecanismo ainda pendente |
| Deploy | `autoDeploy=no`; GitHub Actions dispara Deploy Hooks após os checks, para QA e após merge aprovado em `main` para produção | Mantém deploy condicionado ao CI e às branches de promoção aprovadas | y |
| QA Render | Um ambiente separado de QA recebe as versões das branches de teste; ele não compartilha URLs nem segredos de produção | Necessário para o QA validar sem publicar a versão em produção | y |
| Experiência inicial | Jornada anônima atual, sem gravação de visitantes | AD-015 | y |
| Limites Gemini | IA pública desligada enquanto limites não forem aprovados | Evita consumo externo imprevisível; essa restrição já está registrada em AD-021 | y |

**Open questions:** none para S2. Antes de ativar snapshots D-1 na QA, definir rotina/cadência, acesso, retenção e tratamento de dados pessoais, credenciais, sessões e tokens. Gemini permanece desabilitado publicamente enquanto limites não forem aprovados; as cotas Neon foram verificadas nas fontes oficiais em 10/12/2026.

## Differences from the source

None - the product behavior is preserved; the plan changes only hosting and operations.

## Sources

- Usuário: “Registra o plano do render, porque depois vamos implementar. O da AWS quando precisar a gente recria.” - binding - escolhe Render + Neon como plano atual e adia AWS.
- Usuário: “branch de trabalho [...] PR para uma branch de teste [...] baseada na develop. Se o QA aprovar, aí faço o PR para develop e rodo testes [...] passou tudo, faz o push para main.” - binding - define a promoção feature → QA branch → develop → main.
- Usuário: “Quero um ambiente render separado.” - binding - exige ambiente Render de QA separado da validação pública.
- Usuário: “Neon separado para QA” e “Um ambiente QA fixo, atualizado para cada branch *-test” - binding - escolhe banco isolado da validação pública e par Render QA reutilizado por feature.
- Usuário: “Uma base fixa compartilhada no QA” - binding - todas as revisões QA usam os mesmos dados de QA, isolados dos dados públicos.
- Usuário: “vamos usar bancos locais com dados ficticios” - binding - branches de desenvolvimento usam PostgreSQL local com fixtures fictícias.
- Usuário: “a de QA tem que ser uma cópida D-1 de production” e “QA seja uma base saudável ... acesso a dados reais” - binding - QA valida com dados reais de production do dia anterior.
- [ADR-009](../../../docs/adr/009-local-dev-and-production-snapshot-for-qa.md) - isolamento local e snapshot D-1 para QA.
- [Render Free](https://render.com/docs/free) - cotas, cold start, filesystem efêmero, bloqueio SMTP e orientação de não usar Free para produção.
- [Regiões do Render](https://render.com/docs/regions) - regiões disponíveis e impossibilidade de alterar região após criação.
- [Render Docker](https://render.com/docs/docker) e [Render MCP](https://render.com/docs/mcp-server) - Dockerfile/repositório e limites do MCP para imagens pré-construídas.
- [Neon pricing](https://neon.com/pricing) - franquias Free e suspensão ao atingir limites.
- [Neon plans](https://neon.com/docs/introduction/plans) - franquias Free vigentes verificadas em 10/12/2026.
- [Neon scale to zero](https://neon.com/docs/introduction/scale-to-zero) - pausa após inatividade.
- [Neon connection pooling](https://neon.com/docs/connect/connection-pooling) - conexão agrupada para aplicação e direta para migrações.
- [Render Deploy Hooks](https://render.com/docs/deploy-hooks) - disparar deploys do Render a partir do GitHub Actions.
- [ADR-008](../../../docs/adr/008-render-qa-and-github-actions.md) - ambiente QA fixo e promoção automatizada.
