# Mapa de domínios e módulos

**Status:** limites de módulos confirmados em 01/12/2026 conforme S2 do plano
`.specs/features/application-completion/plan.md`. As classificações de
subdomínios abaixo continuam hipóteses estratégicas, não decisões de deploy.

## Estado do código

O backend é uma aplicação modular única. Os pacotes de domínio ficam em
`backend/src/main/java/com/fazpramim/`:

| Área | O que existe | Limite atual |
| --- | --- | --- |
| `account` | Identidade compartilhada, perfil, credenciais, confirmação/troca de email, recuperação e sessões | Contexto confirmado; não depende de biblioteca ou repertório |
| `library` | Músicas da conta, gêneros, CRUD, importação TXT e enriquecimento de metadados via MusicBrainz | Contexto confirmado; MusicBrainz fica atrás do contrato `MusicBrainzCatalog` |
| `repertoire` | Planejamento manual e por IA, rascunhos, repertórios salvos, ocorrências imutáveis e métricas | Serviços, contratos HTTP e persistência do planejamento estão no módulo; ciclo de repertórios editáveis e métricas seguem nas fatias S3/S4 |
| `common` | Erros HTTP/tipos transversais estáveis e comportamento técnico compartilhado | Não depende de contexto de produto nem contém regras de conta, biblioteca ou repertório |

O frontend tem rotas de conta, perfil e biblioteca ligadas à API. A tela `/demo`
continua isolada e demonstrativa. As migrations ficam em
`backend/src/main/resources/db/migration/`; o PostgreSQL de desenvolvimento é
definido em `compose.yaml`.

## Mapa de subdomínios (classificações candidatas)

| Subdomínio candidato | Classificação | Capacidade e termos | Estado |
| --- | --- | --- | --- |
| Planejamento e repertório | Core | Montar e revisar sequência de show usando somente a biblioteca da conta | Implementado no contexto `repertoire`, consumindo o contrato de consulta de músicas de `library` |
| Biblioteca musical | Supporting, específico do produto | Guardar músicas preparadas pela banda, corrigir metadados e selecionar/importar títulos | CRUD, importação e integração MusicBrainz implementados |
| Conta e acesso | Generic com regras de conta específicas do produto | Identidade compartilhada da banda, perfil, credencial, confirmação e sessão | Implementação existente; conformidade de sessão verificada em S1 |
| Histórico e métricas | Supporting | Ocorrências imutáveis, frequência, periodicidade e rodízio | Snapshots implementados; ciclo de repertório editável e métricas estão planejados em S3/S4 |
| Sugestão por IA | Supporting/técnico | Propor arranjo revisável usando IDs exclusivos da biblioteca | `SuggestionProvider` pertence a `repertoire`; o adaptador Gemini traduz a chamada Spring AI |
| Email transacional | Generic | Enviar confirmação, recuperação e troca de email | Cliente Spring Mail presente; entrega exige Gmail SMTP configurado por ambiente |

As classificações são hipóteses de análise estratégica, não decisões de
implantação. Não implicam serviços separados: o desenho aprovado é aplicação
modular única e síncrona.

## Dependências conceituais

```mermaid
flowchart LR
    Access[Conta e acesso] -->|identidade da conta| Library[Biblioteca]
    Library -->|consulta de músicas por contrato| Planning[Repertoire]
    Planning -->|ocorrências imutáveis| History[Histórico e métricas]
    Library -->|MusicBrainzCatalog| Metadata[Adaptador MusicBrainz]
    Planning -->|SuggestionProvider| Gemini[Adaptador Gemini]
```

As setas representam contratos síncronos dentro do monólito modular, não eventos
ou deploys. Sugestões selecionam somente IDs da biblioteca da conta autenticada.
Importar arquivo abastece a biblioteca e nunca cria repertório.

## Observações sobre limites técnicos

- `account`, `library`, `repertoire` e `common` são os limites de módulos
  confirmados para o monólito modular. Classificações estratégicas permanecem
  hipóteses.
- A consulta de músicas usada por `repertoire` é publicada por `library` como
  `LibrarySongQuery` e retorna `LibrarySong`; o módulo de repertório não importa
  modelos nem repositórios JPA da biblioteca. Outros serviços existentes ainda
  podem depender diretamente de persistência dentro do próprio contexto.
- `common` é dependência compartilhada e deve ficar restrito a contratos e
  componentes transversais realmente comuns.
- O frontend e backend são partes do mesmo produto, com deploy ainda não
  escolhido. Não há serviços internos separados nem mensageria.
- Histórico e métricas pertencem ao contexto `repertoire`, pois compartilham o
  ciclo de vida das ocorrências.

## Regras de produto que limitam o desenho

- Uma conta representa um artista solo ou banda e é compartilhada pelos
  integrantes no escopo inicial.
- Cada música da biblioteca pertence a uma conta. Título e artista são
  obrigatórios; autor, gênero e duração são opcionais. Duração é armazenada em
  segundos.
- TXT usa CSV de duas colunas (`título, artista`), aceita aspas para vírgulas
  internas e limita o arquivo a 50 linhas não vazias. Linha inválida rejeita o
  arquivo inteiro; duplicatas por título normalizado são omitidas sem alterar
  registros já existentes.
- Uma música externa nunca é adicionada à biblioteca ou repertório pela busca de
  metadados. Correções feitas pela banda não podem ser substituídas
  silenciosamente.
- O histórico futuro registra snapshot imutável quando o repertório é salvo.
  Consultar ou copiar o snapshot não cria nova ocorrência.
- Cálculos exatos pertencem ao código/banco; IA pode interpretar métricas e
  propor ajustes corrigíveis.

## Fontes de verdade

`docs/produto.md` define comportamento esperado. `docs/decisoes.md` e os ADRs
registram decisões aceitas e pendências. `docs/arquitetura.md` descreve stack e
direções técnicas. `docs/retomada.md` resume o estado observado mais recente.
