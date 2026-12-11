# ADR-007: Hospedar validação pública no Render com PostgreSQL Neon

- **Date**: 2026-12-10
- **Status**: Accepted
- **Deciders**: Usuário e agente
- **Tags**: hosting, containers, PostgreSQL, cost

## Context and Problem Statement

O Faz Pra Mim precisa de uma URL pública para validar o produto com até 200 acessos por mês, evitando despesas até que o investimento seja justificado. A estimativa anterior de aproximadamente US$ 58/mês para EC2 e RDS convencional foi considerada impraticável. A aplicação já usa Next.js, Spring Boot e PostgreSQL; o usuário confirmou que quer manter o banco e não importar contas ou repertórios de teste.

## Decision Drivers

- Tentar manter o gasto em zero usando planos gratuitos e cobrança por uso.
- Preservar a stack atual e manter as regras do produto no backend Spring.
- Publicar o fluxo anônimo atual, que não persiste dados de visitantes.
- Manter PostgreSQL remoto isolado e sem dados locais de teste.

## Considered Options

- Render para frontend e backend em Docker, Neon para PostgreSQL.
- AWS EC2 com containers e RDS PostgreSQL.
- AWS Lambda e Aurora PostgreSQL Serverless.
- Permanecer somente local até aprovar outro orçamento.

## Decision Outcome

Chosen option: **Render para os dois serviços web Docker e Neon para PostgreSQL**. Os serviços serão construídos de Dockerfiles no repositório, em plano gratuito, com deploy manual e sem domínio próprio. O Neon será isolado, sem dados locais de teste, recebendo schema e catálogo via Flyway; AD-023 define a reutilização do projeto existente e a preservação exclusiva dos seis gêneros entre os dados do produto. S2 foi autorizada separadamente e preparou as branches `production` e `qa`; esta ADR não autoriza criar ou publicar serviços Render.

### Positive Consequences

- Mantém Next.js, Spring Boot, PostgreSQL, JPA e Flyway sem migração de arquitetura.
- Render e Neon oferecem cotas gratuitas, sujeitas aos limites vigentes, com possibilidade de custo zero durante validação.
- Não exige RDS nem recursos AWS para o plano atual.

### Negative Consequences

- Render Free suspende serviços após inatividade, tem franquias compartilhadas e não é recomendado pelo fornecedor para produção.
- Render não lista região em São Paulo; Render permanece em Virginia e, por AD-023, o Neon existente permanece em São Paulo (`aws-sa-east-1`). O usuário aceitou a conexão inter-regional pela rede pública com TLS.
- Render Free bloqueia SMTP nas portas usuais; cadastro e recuperação de conta por email ficam fora da jornada desta validação.
- Cotas atingidas podem suspender serviços e banco; zero custo não é garantia de disponibilidade.
- A integração MCP do Render não cria serviços a partir de imagens pré-construídas; os serviços serão construídos dos Dockerfiles do repositório.
- A IA pública fica desabilitada até existirem limites aprovados e proteção de consumo.

## Links

- [AD-021 em decisões](../decisoes.md)
- [Plano em etapas](../../.specs/features/render-neon-public-validation/plan.md)
- [Render Free](https://render.com/docs/free)
- [Regiões Render](https://render.com/docs/regions)
- [Render MCP](https://render.com/docs/mcp-server)
- [Neon pricing](https://neon.com/pricing)
