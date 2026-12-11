# ADR-001: Usar migrations versionadas para a estrutura do banco

- **Data**: 2026-11-17
- **Status**: Aceita
- **Decisor**: Usuário do produto
- **Tags**: PostgreSQL, persistência

## Contexto e problema

O Faz Pra Mim usará PostgreSQL em Docker, JPA e um schema único para as tabelas do produto. É necessário definir como criar a estrutura inicial e aplicar alterações estruturais futuras de forma reproduzível. Backups agendados protegem os dados, mas não registram nem aplicam mudanças em tabelas, colunas ou índices.

## Opções consideradas

- Migrations versionadas no repositório.
- Alterações manuais sem histórico versionado.
- Geração automática da estrutura pelo Hibernate/JPA.

## Decisão

Usar migrations versionadas com Flyway para criar e evoluir a estrutura PostgreSQL. O usuário selecionou Flyway em 2026-11-19 para a primeira entrega. Backups dos dados serão uma rotina operacional separada.

## Consequências

- A estrutura do banco pode ser recriada e atualizada seguindo a sequência de migrations do projeto.
- Cada alteração estrutural será registrada no controle de versão; migrations já aplicadas em ambientes compartilhados ou permanentes não serão editadas, e mudanças posteriores serão adicionadas em novas migrations.
- O mecanismo de backup, incluindo frequência e retenção, continua sendo definido separadamente.
- Flyway é a ferramenta de execução escolhida; Hibernate não altera automaticamente o schema.

## Referências

- [Decisões do produto](../decisoes.md)
- [Arquitetura](../arquitetura.md)
