# ADR-005: Usar Next.js para o frontend web

- **Data**: 2026-12-10
- **Status**: Aceita
- **Decisor**: Israel Bastos
- **Tags**: frontend, web, arquitetura

## Contexto e problema

O frontend atual usa Expo Router e React Native para entregar a aplicação web. A
direção do produto é uma aplicação SaaS acessada principalmente pelo navegador,
inclusive em celulares, sem depender de recursos nativos do aparelho. O Faz Pra
Mim deverá poder integrar-se futuramente ao Nossa Banda, mas essa evolução não
deve exigir que o frontend assuma as regras de negócio do backend.

## Fatores de decisão

- Usar uma stack orientada à web e baseada em React.
- Manter o Spring Boot como API e autoridade para autenticação, autorização,
  regras de produto, persistência e integrações.
- Permitir executar a interface num runtime Node.js para aprender e operar essa
  parte da aplicação separadamente.
- Evitar desenhar agora a lógica dos planos pagos ainda não implementados.

## Opções consideradas

- Manter Expo/React Native Web.
- Migrar a interface web para Next.js.
- Usar Next.js como backend-for-frontend e encaminhar nele todas as chamadas à
  API Spring.

## Decisão

Usar Next.js como framework do frontend web, executado em Node.js. A interface
continua responsiva para navegadores móveis, mas não terá como requisito criar
aplicativos nativos. O navegador chama diretamente a API Spring Boot; o Next.js
serve a interface e não replica regras de negócio nem intermedeia as chamadas à
API. O Spring Boot permanece responsável por autenticação, autorização,
regras, persistência e integrações.

A migração preserva os contratos de backend implementados. A primeira experiência
pública segue o modo gratuito anônimo aprovado em ADR-006. Planos pagos e seleção
de provedores por plano ficam fora desta etapa.

### Aditivo de hospedagem (AD-021, implementado em S1)

Para manter cookies e CSRF na mesma origem pública, o navegador chama `/api/*`
na origem Next.js. Um Route Handler encaminha método, query, corpo, cookies,
cabeçalhos CSRF e respostas do Spring sem cache ou transformação de produto; o
Spring continua sendo o backend e autoridade única. Esta alteração substitui a
rota direta navegador → Spring somente no transporte dos ambientes hospedados;
não introduz um BFF com regras de produto.

## Consequências

- A interface pode usar rotas e componentes próprios da web e ser executada por
  um servidor Next.js em Node.js.
- As telas atuais precisam ser reconstruídas com componentes web; módulos
  independentes da UI, como regras e catálogo de mensagens, podem ser mantidos.
- A hospedagem passa a operar o frontend Next/Node e o backend Spring como
  processos separados. A topologia AWS, o banco remoto e a CI/CD permanecem para
  um plano posterior.
- O proxy transparente mantém as chamadas do navegador na origem do frontend e
  encaminha cookies de sessão e CSRF ao backend sem alterar os contratos.
- O modo anônimo é uma decisão de produto separada em ADR-006 e usa o Spring
  Boot para chamadas transitórias sem persistência.

## Referências

- [Plano de migração do frontend Next.js](../../.specs/features/frontend-nextjs-migration/plan.md)
- [Arquitetura](../arquitetura.md)
