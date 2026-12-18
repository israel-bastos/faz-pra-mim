# Fluxo de branches

O projeto usa um GitFlow simplificado, com `main` para produção e `develop`
para integração e validação. O trabalho do dia a dia acontece em branches
curtas criadas a partir de `develop`.

```text
feature-modal (local + PostgreSQL local fictício)
  → PR para feature-modal-test
      → Render QA + Neon qa (snapshot D-1 de production)
          ↓ QA aprovado
      PR para develop → PR para main → produção
```

## Branches

- `main`: código integrado, revisado e pronto para produção. Não recebe
  trabalho diretamente.
- `develop`: integração das mudanças aprovadas e destino do ambiente de teste.
- `feature-<resumo>` e `feature-<resumo>-test`: branch de trabalho e sua
  branch de QA correspondente. As duas são temporárias; a branch de teste
  parte de `develop` e é revisada no ambiente Render QA antes da PR para
  `develop`. Desenvolvimento na branch de trabalho usa PostgreSQL local com
  dados fictícios; a branch de teste publicada usa o banco Neon de QA.
- `fix/<resumo>`, `docs/<resumo>` e `chore/<resumo>`: branches curtas para
  correções, documentação e manutenção. Não são mantidas depois do merge.

Não existe uma branch permanente para desenvolvimento local. Cada pessoa cria
uma branch de trabalho e sua branch QA a partir de `develop`, abre PR entre
elas, e após QA aprovado abre PR da branch QA para `develop`.

## Ciclo de trabalho

1. Atualize `develop` e crie uma branch de trabalho, por exemplo `feature-modal`.
   Execute frontend e backend localmente; o perfil local usa `DB_URL` do `.env`
   ignorado pelo Git, atualmente apontado a `localhost:5432/fazpramim`. Use
   dados fictícios, sem conexão a Neon.
2. Crie a branch de teste correspondente, por exemplo `feature-modal-test`, a
   partir de `develop`.
3. Abra uma PR da branch de trabalho para a branch `*-test`. Após integrar a
   versão candidata, GitHub Actions publica esse commit no par fixo de serviços
   Render QA, conectado à branch Neon `qa` compartilhada pelas features. Antes
   da revisão, QA deverá representar um snapshot D-1 de `production`, com dados
   reais do produto; gravações de QA permanecem isoladas da branch `production`.
4. O QA valida pela URL separada do Render. O ambiente fixo recebe uma feature
   por vez. Se reprovar, corrija na branch de trabalho e atualize a branch de
   teste para nova revisão.
5. Após aprovação do QA, abra uma PR da branch de teste para `develop`.
   Explique o problema, a solução e como validar; resolva comentários.
6. Os checks de frontend e backend precisam passar antes de mesclar a PR para
   `develop`. Faça squash merge e apague as branches temporárias concluídas.
7. Quando a integração estiver pronta para produção, abra uma PR de `develop`
   para `main`. Revise a PR e aguarde os checks obrigatórios.
8. Após o merge em `main`, GitHub Actions aciona o deploy de produção no Render
   somente se os checks passarem. O Render constrói os containers dos Dockerfiles
   do commit integrado.

O repositório mantém código, testes, configuração necessária para construir e
executar o produto e documentação durável de decisões e operação. Planos de
uma feature e notas de trabalho são temporários; não devem permanecer nas
branches estáveis depois da implementação.

Branches sugeridas:

```text
feat/email-confirmation
fix/library-pagination
docs/github-flow
chore/refresh-dependencies
```

## Inicialização local

Em 11/12/2026, o repositório foi reinicializado localmente com `main` como
branch inicial. O desenvolvimento pode continuar sem commits até a revisão
do conteúdo que vai compor o primeiro commit. A partir desse commit, crie
`develop` na mesma base e use-a para criar as branches de trabalho e QA.
Ao publicar, associe `origin` ao novo repositório GitHub e envie `main` e
`develop` antes de configurar o fluxo de PRs.

Depois dessa inicialização, toda promoção para produção passa por PR de
`develop` para `main`. Os commits de branches curtas entram por squash merge,
para que arquivos temporários de planejamento e commits intermediários não
permaneçam no histórico estável.

## Proteção no GitHub

Depois de publicar as branches e os primeiros resultados de CI, configure as
regras de proteção em **Settings → Rules → Rulesets** (ou **Branches → Add
branch protection rule**):

- exigir pull request para `develop` e `main`;
- exigir os checks de frontend e backend;
- exigir resolução das conversas de revisão;
- bloquear force-push e exclusão de `main` e `develop`;
- não exigir aprovação independente enquanto o repositório for operado por
  uma única pessoa.

As regras são configurações do GitHub, não podem ser impostas pelo workflow.
Os checks só podem ser selecionados depois de publicarem resultados ao menos
uma vez.

## CI e deploy

GitHub Actions já roda os checks de frontend e backend em PRs para `develop` e
`main`, e em pushes nessas branches. Os checks atuais são typecheck, testes,
lint e build do frontend, mais `mvn verify` no backend. Após push em `main`, o
workflow publica os artefatos web e JAR por 14 dias.

Render e Neon são o destino da validação pública (AD-021). AD-022 adiciona um
ambiente Render de QA e Deploy Hooks disparados por GitHub Actions. O workflow
`deploy-qa.yml` recebe pushes em `feature-*-test`, atualiza os dois serviços
com o SHA do push e informa o SHA no resumo quando ambos estão ativos.
Coordene a publicação da próxima versão com quem estiver revisando a atual.
Em produção, o job `Request Render production deploys` só roda após
os checks de frontend e backend do push em `main`. Ele envia o SHA validado
aos dois Deploy Hooks e registra os IDs aceitos no resumo da execução.
O histórico do Render confirma quando os dois deploys ficam ativos.
`autoDeploy` fica desligado nos serviços Render.

## Ambientes e segredos

- No GitHub Actions, configure `RENDER_QA_BACKEND_DEPLOY_HOOK` e
  `RENDER_QA_FRONTEND_DEPLOY_HOOK` com os hooks dos serviços QA.
  `RENDER_QA_API_KEY` permite ao workflow consultar os deploys pelo ID
  retornado pelo Render e confirmar o SHA ativo.
- Para produção, configure `RENDER_PRODUCTION_BACKEND_DEPLOY_HOOK` e
  `RENDER_PRODUCTION_FRONTEND_DEPLOY_HOOK` com os hooks do par público.
  No Render, use `/api/genres` como health check do backend e `/` no frontend.

- A hospedagem Render + Neon e o proxy de `/api` na origem Next.js estão
  registrados no plano em etapas. O frontend usa `BACKEND_URL` apenas no
  runtime do servidor Next.js para localizar o backend; não prefixar essa
  variável com `NEXT_PUBLIC_` e nunca incluir chaves ou credenciais nela.
- Configure as variáveis privadas da API no serviço backend do Render.
  Inclua a URL JDBC, usuário e senha do PostgreSQL escolhido, o segredo JWT e
  as origens/URLs públicas necessárias. Para geração com OpenAI, configure a
  chave no backend e as cotas da AD-026. Deixe o SMTP sem credenciais no
  plano Free, que bloqueia as portas de SMTP. Não passe segredos como argumentos de
  build nem os copie para a imagem Docker.
- Configure a conexão com o PostgreSQL escolhido usando `DB_URL`,
  `DB_USERNAME` e `DB_PASSWORD`. O perfil local lê `.env` e usa PostgreSQL local
  com dados fictícios. Para Neon, use `jdbc:postgresql://HOST/production?sslmode=require&channelBinding=require`
  em `DB_URL` e informe usuário e senha nos campos separados.
  O Render QA usa a branch Neon `qa`. O snapshot D-1 de `production` será
  definido em etapa separada; o Render público usa a branch `production`.
  Nenhum fluxo de feature local aponta diretamente para `qa` ou `production`.
- Para desenvolvimento local, mantenha valores próprios em arquivos `.env`
  ignorados pelo Git. Versione apenas `.env.example` com nomes de variáveis e
  valores fictícios.

O estado S2 foi criado com apenas os seis gêneros em ambas as branches Neon.
Ainda não há dados reais de produto para QA copiar. Antes de ativar snapshots,
defina a rotina de atualização, o acesso e o tratamento de dados pessoais,
credenciais, sessões e tokens. Ver AD-024 e ADR-009.

A aplicação Next.js é construída para runtime Node. O Render usa os
Dockerfiles do repositório; os contextos são `frontend/` e `backend/`.
Os health checks de QA usam `/` no frontend e `/api/genres` no backend.
O backend Spring lê a porta `PORT` do ambiente; localmente usa `8080`
como padrão.
