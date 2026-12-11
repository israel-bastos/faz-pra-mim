# ADR-009: Usar dados locais fictícios no desenvolvimento e snapshot D-1 em QA

- **Date**: 2026-12-10
- **Status**: Accepted
- **Deciders**: Usuário
- **Tags**: database, development, QA, data

## Context and Problem Statement

Branches de trabalho são usadas para desenvolver funcionalidades e precisam de
baixa latência sem alterar o banco compartilhado de QA. Ao mesmo tempo, QA deve
validar mudanças antes da promoção com registros reais e representativos de
production. O projeto já mantém uma branch Neon fixa para QA, separada de
production.

## Decision Drivers

- Manter o ciclo local de desenvolvimento rápido e isolado.
- Dar ao QA acesso a dados reais recentes antes da promoção.
- Impedir que alterações de teste atinjam production.

## Considered Options

- Apontar branches locais de feature diretamente para Neon QA.
- Manter QA somente com dados fictícios.
- Usar PostgreSQL local fictício no desenvolvimento e um snapshot D-1 de
  production na branch Neon compartilhada de QA.

## Decision Outcome

Chosen option: **PostgreSQL local com dados fictícios durante o desenvolvimento
e uma cópia D-1 de production na QA**. A branch Git não escolhe o banco: o
backend local usa `DB_URL` e, no perfil local atual, `.env` aponta para
`localhost:5432/fazpramim`. A branch de trabalho `feature-modal` não usa Neon.

Quando uma versão for preparada para revisão, sua branch `feature-*-test` será
publicada no ambiente Render QA e usará a branch Neon fixa `qa`. Essa base deve
representar production no dia anterior e conter dados reais do produto; ela
permanece isolada de production para que testes possam gravar sem alterar a
origem. O objetivo é permitir que QA avalie a versão com dados reais por meio da
aplicação de QA. Esta decisão supersede, somente para snapshots QA posteriores,
a regra de manter a branch QA apenas com gêneros estabelecida no baseline S2;
não altera o estado nem a política de escrita da branch `production`.

No estado atual após S2, `production` e `qa` contêm somente os seis gêneros; um
snapshot tirado agora ainda não teria registros reais de contas, músicas ou
repertórios. Nenhum banco foi alterado ao registrar esta decisão. Antes de
automatizar a cópia, devem ser definidos a rotina de atualização e os controles
de acesso, retenção e tratamento de dados pessoais e das tabelas de credenciais,
sessões e tokens.

### Positive Consequences

- O desenvolvimento fica rápido e não contamina a base compartilhada de QA.
- QA pode validar cenários reais e recentes sem conexão direta a production.

### Negative Consequences

- Os dados de QA ficam defasados em relação a production por até um dia.
- Copiar dados reais aumenta a exposição fora de production e exige regras de
  acesso, retenção e tratamento antes de ativar a rotina.
- O conjunto fictício local precisa ser mantido para acompanhar o schema.

## Links

- [AD-024 em decisões](../decisoes.md)
- [ADR-008: QA e GitHub Actions](008-render-qa-and-github-actions.md)
- [Plano Render + Neon](../../.specs/features/render-neon-public-validation/plan.md)
