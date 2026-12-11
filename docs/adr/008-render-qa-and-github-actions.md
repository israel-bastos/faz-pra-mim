# ADR-008: Separar QA no Render e promover deploy com GitHub Actions

- **Date**: 2026-12-10
- **Status**: Accepted
- **Deciders**: Usuário e agente
- **Tags**: hosting, QA, GitHub Actions, deployment

## Context and Problem Statement

O plano Render + Neon (ADR-007) cobre a validação pública, mas não oferece um
ambiente remoto separado para QA. O fluxo de trabalho precisa permitir que uma
feature seja revisada antes de integrar em `develop` e publicar em `main`.

## Decision Drivers

- QA precisa revisar uma URL separada da validação pública.
- Alterações não podem atingir o banco público antes da aprovação e promoção.
- Manter o número de recursos compatível com a validação gratuita.
- O deploy de produção precisa depender dos checks e do merge em `main`.

## Decision Outcome

Criar um par fixo de serviços Render Docker para QA, separado do par público.
Cada feature usa uma branch de teste `feature-*-test` baseada em `develop`; após
integrar a branch de trabalho nessa branch de teste, GitHub Actions publica seu
commit no Render QA via Deploy Hooks. QA revisa a versão pela URL de QA. Após
aprovação, abre-se uma PR da branch de teste para `develop`, protegida pelos
checks de frontend e backend. A promoção de `develop` para `main` continua por
PR. Após merge em `main` e checks aprovados, GitHub Actions dispara os Deploy
Hooks do par Render público.

Usar um projeto Neon exclusivo com duas branches fixas, `qa` e `production`,
cada qual com database `production`. Todas as features e pessoas de QA
compartilham a branch `qa`; ela é distinta da branch pública `production`. As
cotas de compute são compartilhadas entre branches do projeto. O QA é serial:
somente uma versão candidata ocupa o par Render QA por vez. URLs de deploy e
credenciais permanecem em GitHub Actions Secrets ou em variáveis privadas dos
serviços Render; `autoDeploy` permanece desabilitado.

Esta decisão atualiza o processo de deploy manual registrado em ADR-007; a
escolha de Render, Neon, Virginia, Dockerfiles no repositório e URLs
`onrender.com` continua vigente. S2 preparou as branches Neon; serviços Render,
workflows e deploys ainda não foram criados.

## Positive Consequences

- QA valida remotamente antes da integração em `develop`.
- Dados de QA não se misturam com os da validação pública.
- O mesmo par de serviços e branch Neon QA é reutilizado por feature.
- Produção só recebe deploy depois do merge em `main` e dos checks aprovados.

## Negative Consequences

- Features não podem ser revisadas em paralelo no único ambiente QA.
- Features compartilham o banco QA; testes precisam usar dados sintéticos e
  não podem depender da ordem deixada por outra feature.
- Os quatro serviços Render compartilham cotas gratuitas do workspace; as
  franquias e o custo total precisam ser conferidos antes do provisionamento.
- As branches Neon compartilham as cotas de compute do projeto.
- GitHub Actions, Deploy Hooks e regras de proteção de branches ainda precisam
  ser implementados/configurados.

## Links

- [AD-022 em decisões](../decisoes.md)
- [Plano em etapas](../../.specs/features/render-neon-public-validation/plan.md)
- [Deploy Hooks do Render](https://render.com/docs/deploy-hooks)
