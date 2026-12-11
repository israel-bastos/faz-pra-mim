# Checks — Next.js e primeiro lançamento gratuito

Status apurado em 10/12/2026. Critérios que exigem inspeção visual ou jornada
completa estão pendentes; os testes automatizados não substituem essa revisão.

| Critério | Check/prova | Estado |
| --- | --- | --- |
| S1.1–S1.2: `/` abre a jornada visitante sem login e sem navegação de conta | HTTP `GET /` retornou 200; revisão de `src/app/page.tsx` e ausência de links de conta na tela visitante | Parcial: HTTP ok; falta inspeção visual |
| S1.3: rotas de conta mantêm os fluxos Spring atuais | Rotas Next existem em `[...segments]/page.tsx` e `account-routes.tsx` | Pendente: páginas são parciais; biblioteca autenticada ainda não tem os recursos anteriores |
| S1.4: instalar, tipos, testes, lint e build Next | `npm run typecheck`, `npm test` (14), `npm run lint`, `npm run build` passaram durante a implementação; `npm ci` ainda não foi executado | Parcial |
| S1.5: workflow valida Next sem segredos | Revisão de `.github/workflows/ci.yml` | Parcial: configuração revisada; GitHub Actions não foi executado |
| S1.6–S1.7: responsividade, acessibilidade e catálogo | CSS semântico/responsivo e catálogo pt-BR implementados | Pendente: browser host indisponível; nenhuma inspeção visual foi feita |
| S2: biblioteca temporária, importação, MusicBrainz e regras manuais | 4 testes Node em `guest-workspace.test.mjs`; HTTP smoke test apenas da rota principal | Parcial: automatizados locais passam; fluxo completo não foi exercitado no navegador |
| S3: sugestão anônima sem persistência, revisão e impressão | `GuestSuggestionServiceTest` (3), `GuestSuggestionSecurityTest` (1); backend envia somente dados do pedido ao provedor e retorna seleção transitória | Parcial: contratos/testes passam; IA real e fluxo visual não foram exercitados |
| S4.1–S4.5: saída Next, sem Expo runtime, docs e `/demo` 404 | `npm ls expo expo-router react-native react-native-web --depth=0` sem dependências; HTTP `/demo` = 404; `npm run build` passou; README/CI revisados | Parcial: falta confirmar todos os documentos/caminhos de artefato |
| Regressão geral backend | `mvn -f backend/pom.xml test`: 75 testes, 0 falhas, 0 erros | Passou |
| Higiene de diff | `git diff --check` | Passou |

Bloqueadores de publicação continuam fora desta etapa: limites públicos na borda
AWS e revisão dos termos MusicBrainz/tratamento de dados do provedor de IA.
