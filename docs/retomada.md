# Ponto de retomada

Atualizado em 18/12/2026.

## Estado atual

- A [PR #15](https://github.com/israel-bastos/faz-pra-mim/pull/15) reúne o piloto de contas e o planejamento com duração e meta por set. O commit `8ee67c3` passou no [CI](https://github.com/israel-bastos/faz-pra-mim/actions/runs/50382552844), foi [publicado em QA](https://github.com/israel-bastos/faz-pra-mim/actions/runs/50359519685) e recebeu aprovação do usuário. O banco local foi reinicializado conforme AD-028, com Flyway V1–V12 aplicadas.
- O planejamento em `/library` e os dois endpoints de sugestão usam sets de 1–120 minutos, soma derivada, metas flexíveis e validação de capacidade por set. A meta inicial editável é de 15 músicas por set. A suíte local do backend passou com 104 testes. Também passaram lint, typecheck, teste focado das regras e build Next.js.
- Revisão local ativa: frontend em `http://localhost:8081`, API em `http://localhost:8080`; ambos responderam HTTP 200. O perfil local recriou `admin@local.test`; a senha configurada no `.env` não foi alterada.
- O [Faz Pra Mim de produção](https://faz-pra-mim.onrender.com/) roda a revisão `8fabc97`, com OpenAI GPT-6 Luna como único provedor de sugestão. As cotas públicas são de 50 solicitações por dia, até 10 por visitante (AD-026).
- A configuração simplificada passou nos 89 testes do backend e em uma geração no QA. Após o deploy, a API pública retornou HTTP 200 para uma sugestão fictícia de 60 minutos. [QA](https://github.com/israel-bastos/faz-pra-mim/actions/runs/48857768147) · [Produção](https://github.com/israel-bastos/faz-pra-mim/actions/runs/48860294730)
- O backend local usa PostgreSQL em Docker, com banco `fazpramim`. O perfil `local` carrega o `.env` da raiz. QA e produção usam ambientes separados conforme [o fluxo de entrega](github-flow.md).
- A remoção das variáveis legadas do Gemini e do seletor de provedor foi confirmada nos backends de QA e produção no Render.

## Cadastro e biblioteca com frase de recuperação

- Cadastro e redefinição usam frase armazenada somente como hash, sem envio de email. A redefinição incrementa `credentialVersion`, revoga refresh tokens e limita tentativas por identificador e origem em janelas de 15 minutos.
- Verificações desta etapa: 16 testes de `AccountAuthenticationServiceTest` aprovados. As migrations Flyway V11 e V12 foram aplicadas ao banco local reinicializado.
- S3: após login, `/library` usa a interface principal anterior, agora conectada aos endpoints autenticados para listar, incluir, editar, classificar, importar e excluir músicas da conta. A fila de associação automática também usa o endpoint autenticado; os metadados vinculados são persistidos. O limite vigente é de 50 linhas por arquivo, então o cenário de 100 músicas usa dois arquivos. A validação visual e o fluxo de rotas passaram em Playwright com dados de API simulados; a conferência da persistência real em outro navegador segue pendente.
- Para a validação local de contas, `/` encaminha sessões válidas para `/library` e visitantes para `/login`. A experiência anônima não tem rota ativa durante essa validação; a jornada anônima continua sendo a decisão de produto vigente e poderá ser reativada depois. A montagem do show nesta interface continua limitada à sessão atual.

## Pendências

- O snapshot D-1 de produção para QA fica para uma etapa própria (AD-024).
- Confirmar a execução da reinicialização dos bancos remotos prevista na AD-028 antes da promoção para produção.

## Referências

- [Produto](produto.md), [decisões vigentes](decisoes.md) e [arquitetura](arquitetura.md) são as referências para mudanças.
- Os planos e as verificações do [piloto de contas](https://github.com/israel-bastos/faz-pra-mim/tree/8ee67c3432bdb83a27f30eca8eae951a60bde516/.specs/features/account-library-pilot) e do [planejamento por set](https://github.com/israel-bastos/faz-pra-mim/tree/8ee67c3432bdb83a27f30eca8eae951a60bde516/.specs/features/set-duration-planning) estão preservados no commit aprovado em QA.
- O Faz Pra Mim é o produto independente atual. A futura integração com o SaaS Nossa Banda ainda será definida.
- A retomada anterior está preservada no Git local e pode ser consultada com `git show archive/retomada-2026-12-11:docs/retomada.md`.
