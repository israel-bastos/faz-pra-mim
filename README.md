# Faz Pra Mim

Aplicação para artistas solo e bandas organizarem a biblioteca de músicas e,
em etapas futuras, planejar repertórios. A conta representa um artista ou banda
e é compartilhada pelos integrantes no escopo inicial.

## Estrutura

- `frontend/`: aplicação Expo/React Native/TypeScript para web. Inclui cadastro,
  login, confirmação e recuperação de email, perfil, biblioteca conectada à API
  e protótipo local em `/demo`.
- `backend/`: API Spring Boot organizada nos pacotes `account`, `library` e
  `common`, com persistência JPA/PostgreSQL e migrations Flyway.
- `docs/`: especificação de produto, decisões, arquitetura, mapa de domínios e
  ponto de retomada.
- `compose.yaml`: PostgreSQL para desenvolvimento local.
- `.github/workflows/ci.yml`: CI em pull requests e entrega de artefatos após
  integração em `main`.

## Estado

Conta/acesso e biblioteca têm implementação inicial no frontend e backend.
Planejamento persistido de repertório, histórico/métricas, geração por IA e
consulta MusicBrainz ainda não estão implementados. O protótipo `/demo` não usa
backend nem persiste dados.

Para o estado e as limitações mais recentes, consulte
[`docs/retomada.md`](docs/retomada.md). Para executar o frontend, veja
[`frontend/README.md`](frontend/README.md). Configuração e decisões técnicas
estão em [`docs/arquitetura.md`](docs/arquitetura.md).

O fluxo de branches, pull requests, checks e entrega está em
[`docs/github-flow.md`](docs/github-flow.md). O deploy automático depende da
escolha de hospedagem para frontend e backend.
