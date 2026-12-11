# ADR-006: Oferecer modo gratuito anônimo e sem persistência

- **Data**: 2026-12-10
- **Status**: Aceita
- **Decisor**: Israel Bastos
- **Tags**: produto, backend, privacidade

## Contexto e problema

O primeiro lançamento público do Faz Pra Mim deve permitir uso imediato sem
login ou cadastro. O fluxo atual pressupõe conta, persiste biblioteca e rascunhos
e calcula métricas a partir de ocorrências. A experiência gratuita inicial
precisa apoiar planejamento manual e sugestão por IA durante uma única visita,
sem criar histórico.

## Fatores de decisão

- Abrir a funcionalidade principal sem exigir identidade ou cadastro.
- Manter a biblioteca e o roteiro somente enquanto a página estiver carregada.
- Preservar as telas e APIs de conta para uso futuro no SaaS Nossa Banda.
- Manter regras e integrações no Spring Boot, sem colocar segredos no frontend.
- Não projetar agora planos pagos ou seleção de provedores por assinatura.

## Opções consideradas

- Exigir conta e salvar um rascunho no banco, como no fluxo atual.
- Oferecer sessão anônima em memória no navegador e chamadas transitórias ao
  backend para MusicBrainz e IA.
- Criar uma conta temporária no backend para cada visitante.

## Decisão

Lançar primeiro o modo gratuito anônimo. O frontend abre diretamente a
experiência do Faz Pra Mim; a pessoa pode incluir músicas manualmente ou por
TXT, pesquisar correspondências no MusicBrainz, montar o repertório manualmente
ou pedir uma sugestão da IA e imprimir/salvar o resultado em PDF. A biblioteca,
o planejamento e a sugestão ficam apenas na memória da página. Recarregar ou
fechar a página encerra a sessão e perde esses dados. O modo gratuito não
persiste registros no banco e não apresenta histórico nem métricas.

Chamadas ao MusicBrainz e ao provedor atual de IA passam pelo Spring Boot e
retornam resultados transitórios; credenciais dos provedores ficam no backend.
Os dados enviados à IA são usados para a solicitação, sem gravação do modo
visitante no banco do Faz Pra Mim. As telas e fluxos de conta permanecem no
código, mas não são apresentados na navegação pública. Planos pagos e a
integração futura ao SaaS serão decididos separadamente.

## Consequências

- Visitantes não precisam criar conta e não encontram métricas dependentes de
  histórico.
- Atualizar ou fechar a página elimina a biblioteca e o roteiro temporários.
- O backend precisa oferecer operações públicas transitórias de catálogo e
  sugestão, sem persistir estado de visitante.
- A aplicação precisa controlar o uso das APIs públicas e confirmar os termos
  dos provedores antes de liberar o serviço publicamente.
- Os fluxos de conta atuais permanecem disponíveis para futura integração,
  separados da navegação pública anônima.

## Referências

- [Decisões do produto](../decisoes.md) (AD-015)
- [Plano de migração e modo gratuito](../../.specs/features/nextjs-guest-launch/plan.md)
