# Estado de decisões

## Decisions

| ID | Decision | Rationale | Status | Date |
| --- | --- | --- | --- | --- |
| AD-028 | Configure 1–3 sets with 1–120 whole minutes each; derive total as their sum; use flexible positive song-count targets; require known-duration capacity and returned songs to exceed each target; reset local, QA, and production product data and rebuild through Flyway. | Replace a single total-duration target without inventing durations for old rows; user authorized a complete reset. | active | 2026-12-18 |

- **AD-024 (2026-12-10)** — Branches de trabalho de feature usam PostgreSQL local e dados fictícios. QA usa a branch Neon `qa` como snapshot D-1 de production, com dados reais de produto para validação antes da promoção; nenhum teste aponta direto para production. S2 ainda deixou `production` e `qa` somente com os seis gêneros, então não há dados reais a copiar hoje. Cadência/automação, acesso, retenção e tratamento de dados pessoais, credenciais, sessões e tokens ainda precisam de definição antes de habilitar cópias. Nenhum banco foi alterado ao registrar a decisão. Ver ADR-009.
- **AD-023 (2026-12-10, S2 concluída)** — Reutilizar o projeto Neon exclusivo `faz-pra-mim` no plano Free, em `aws-sa-east-1`, apesar do Render em Virginia. O usuário confirmou: “Mantenha SP então.”; aceitar comunicação inter-regional pela rede pública com TLS. Branches `production` e `qa` estão prontas, cada uma com database PostgreSQL `production` e schema Flyway V8. Tabelas de produto contêm somente os seis gêneros aprovados (`MPB`, `Pagode`, `Pop Rock`, `Rock`, `Samba`, `Sertanejo`); as demais tabelas de produto estão vazias e o histórico técnico do Flyway foi preservado.
