# Arquitetura e padrões técnicos

Este documento distingue a arquitetura observada no código, decisões aprovadas
e direções ainda propostas. O Faz Pra Mim é independente do OrganizaBanda; esse
projeto serviu somente como referência técnica.

## Arquitetura observada

O planejador manual persiste a classificação das músicas, um rascunho por conta
e snapshots históricos imutáveis em tabelas próprias com Flyway.

O planejador por IA tem rascunho próprio, itens com momento sugerido e snapshots
no mesmo histórico imutável. A geração síncrona usa a API Responses da OpenAI e só
aceita IDs de músicas da biblioteca autenticada.

Rascunhos manuais e de IA, repertórios salvos e ocorrências guardam configurações
relacionais de 1 a 3 sets (duração e meta de músicas). O total estimado é derivado
pela soma dos sets. A migration V12 substitui as antigas colunas de duração total
e quantidade de sets; os ambientes precisam ser reinicializados conforme AD-028
antes de receber esta versão.

O catálogo de gêneros do show é persistido como strings em `tb_genres.name` e
consultado pelo endpoint público `GET /api/genres`, em ordem alfabética. O enum
`MusicGenre` define os seis nomes suportados; a V8 acrescenta MPB e Pop Rock aos
quatro nomes anteriores, preservando seus IDs. A UI consome essa lista.

- Monorepo com `backend/` e `frontend/`, com builds separados.
- Backend: Java 25, Maven e Spring Boot 4.1.2. Usa Spring MVC, Validation,
  Spring Data JPA, Spring Security, OAuth2 Resource Server/JWT, Spring Mail,
  Flyway e PostgreSQL. As dependências estão em `backend/pom.xml`.
- Frontend: Next.js App Router, React e TypeScript, direcionado à web e
  executado em Node.js. Tailwind CSS 4 usa o loader `@tailwindcss/turbopack`;
  tema e estilos compartilhados ficam em `src/app/globals.css`. A configuração
  de dependências fica em `frontend/package.json`.
- Pacotes backend: `account`, `library`, `repertoire` e `common`. O contexto de
  repertório tem seus próprios serviços, controllers, DTOs e persistência;
  `common` concentra tipos técnicos compartilhados, sem regras de produto.
- Conta/acesso inclui perfil, credenciais locais, tokens de email, sessões,
  segurança e endpoints HTTP. Biblioteca inclui `Song`, serviços de CRUD e
  importação TXT, repositório/model JPA e controllers.
- A biblioteca consulta o MusicBrainz por uma porta de aplicação implementada
  no adaptador `library.adapters.musicbrainz`; configuração e User-Agent ficam
  no backend. A consulta é síncrona, aplica intervalo mínimo de 1,2 segundo e
  possui limites de conexão/leitura. A aplicação procura automaticamente
  gravações sem MBID, vincula a primeira correspondência exata de título e
  artista e persiste o MBID junto à música por migration versionada. A coluna
  interna `musicbrainz_names_allowed` registra se uma música veio de TXT e
  autoriza substituir título/artista pelos valores exatos retornados; é
  desativada quando o usuário corrige título ou artista manualmente.
- `backend/src/main/resources/db/migration/V1__create_account_and_song_tables.sql`
  cria as tabelas iniciais de conta, credenciais, tokens, sessões e músicas.
  `compose.yaml` define o PostgreSQL de desenvolvimento.
- O frontend contém as rotas de login, cadastro, confirmação, redefinição,
  perfil e biblioteca. `frontend/src/api.ts` concentra as chamadas HTTP e
  `frontend/src/i18n/pt-BR.ts` contém o catálogo visível.
- A rota pública `/` oferece a jornada gratuita sem conta, com biblioteca e
  planejamento em memória. Rotas Next iniciais para conta estão disponíveis
  diretamente, sem links na jornada pública; a biblioteca autenticada ainda
  não foi portada por completo. `/demo` retorna 404.

## Decisões aprovadas

- O produto é uma aplicação independente acessível por URL, com backend
  modular único, comunicação síncrona e API REST nível 2 sem HATEOAS.
- O backend usa Spring MVC, JPA, PostgreSQL em Docker, um schema de produto e
  migrations versionadas com Flyway. Hibernate não altera o schema.
- Frontend migrado para Next.js App Router em Node.js. O navegador chama `/api/*`
  na mesma origem e o servidor Next.js encaminha essas requisições ao Spring
  Boot por proxy transparente em runtime, preservando método, query, corpo,
  cookies e CSRF sem aplicar regras de produto nem transformar respostas. O
  backend continua dono da API e das regras. A experiência gratuita mantém
  estado em memória e endpoints anônimos transitórios no backend. Ver ADR-005,
  ADR-006 e o plano `.specs/features/nextjs-guest-launch/plan.md`.
- Primeiro lançamento gratuito: modo anônimo com estado somente na memória da
  página. Chamadas transitórias de MusicBrainz e IA passam pelo Spring Boot.
  Para aplicar a cota de IA, o backend mantém somente contadores diários, um
  global e um por identificador aleatório de navegador. A reserva é atômica
  no PostgreSQL e acontece antes da chamada; falhas do provedor consomem a
  reserva porque a solicitação pode ter chegado à OpenAI. O cookie assinado, HttpOnly,
  SameSite=Lax e Secure em produção tem validade de dois dias e fica restrito
  ao endpoint de sugestões. O teto global se aplica mesmo sem o cookie.
  O dia segue o fuso do Pacífico, usado pelos contadores já existentes.
  Histórico, rascunhos salvos e métricas ficam
  fora dessa jornada; devem voltar quando a biblioteca autenticada for portada
  integralmente para Next.js. Ver ADR-006 e AD-015.
- Autenticação inicial local por email/senha com frase obrigatória para
  recuperação. O cadastro inicia sessão sem confirmação ou envio de email; a
  frase fica armazenada somente como hash. O backend emite access JWT em cookie HttpOnly de 15 minutos e
  refresh token opaco rotativo de 30 dias, persistido como hash. Cookies usam
  SameSite=Lax e Secure em HTTPS; mutações usam CSRF com `XSRF-TOKEN` e
  `X-XSRF-TOKEN`. Ver ADR-003.
- Logout revoga o refresh token da sessão e limpa cookies; access JWT já emitido
  pode seguir válido até expirar, no máximo 15 minutos. Redefinir senha
  incrementa `credentialVersion`, revoga refresh tokens e invalida imediatamente
  access JWTs antigos. Ver ADR-004.
- A identidade da conta é compartilhada pelos integrantes da banda. A
  autorização deriva a conta do principal autenticado.
- Textos apresentados ao usuário ficam em catálogo central pt-BR; códigos de
  erro do domínio/API são estáveis. O conteúdo informado pela banda não é
  traduzido.
- Regras detalhadas de produto e sessão estão em `docs/produto.md`,
  `docs/decisoes.md` e ADRs.

## Organização e limites de domínio

Os módulos confirmados são `account`, `library`, `repertoire` e `common`, dentro
do mesmo processo síncrono. A classificação estratégica dos subdomínios continua
candidata e está documentada em `docs/mapa-dominios.md`. Planejamento manual e
por IA pertencem ao código de `repertoire`; o contrato `LibrarySongQuery` permite
consultar músicas sem importar a persistência de `library`. A OpenAI é acessada
por `SuggestionProvider`, implementado pelo adaptador do provedor.

O código segue parcialmente a separação por camadas, mas não aplica Ports and
Adapters de forma estrita em todos os módulos. Os contratos entre `library` e
`repertoire` e o adaptador da OpenAI já estão explícitos; outras dependências
internas de persistência podem ser refinadas conforme necessárias às próximas
fatias, sem adicionar abstrações por antecipação.

## Direções técnicas ainda não concluídas

- DDD orienta a modelagem e Ports and Adapters é a direção de dependências; os
  limites dos módulos estão confirmados no plano de conclusão da aplicação e
  seguem sendo aplicados incrementalmente.
- O ciclo de repertório editável, ocorrência imutável e métricas continua em
  implementação nas fatias S3/S4. Cada criação gera uma ocorrência; consultar
  ou copiar não cria nova ocorrência.
- A integração MusicBrainz está implementada para consultar metadados de músicas
  da biblioteca. O uso comercial/licenças precisa ser regularizado antes de
  lançamento público com expectativa de receita.
- O adaptador da OpenAI implementa `SuggestionProvider`. Os critérios e a validação
  da sugestão pertencem a `repertoire`. Métricas exatas, limites e cálculos
  devem ser executados pelo código/banco; a IA só pode escolher IDs da biblioteca
  autenticada e suas sugestões devem ser revisáveis.
- Hospedagem escolhida para validação pública: quatro serviços web Docker no
  Render, divididos em frontend/backend de QA e frontend/backend públicos, e um
  projeto Neon exclusivo com branches `qa` e `production` (AD-021/022,
  ADR-007/008). O par QA e a branch `qa` são fixos e compartilhados entre features;
  só uma versão de QA ocupa o ambiente por vez. Os dois ambientes usam URLs e
  dados separados; as cotas Neon são compartilhadas pelas branches no projeto.
  PostgreSQL local em Docker permanece para desenvolvimento. A hospedagem usa
  URLs `onrender.com` e deploy via GitHub Actions Deploy Hooks com
  `autoDeploy=no`. Render permanece em Virginia. Por AD-023, o projeto Neon
  existente permanece em São Paulo (`aws-sa-east-1`), com comunicação entre
  regiões pela rede pública e TLS.
  As branches Neon `qa` e `production` usam database `production`, com schema
  versionado pelo Flyway. O desenvolvimento usa PostgreSQL local com dados
  fictícios. O snapshot D-1 para QA permanece pendente conforme AD-024. A
  jornada pública é anônima e usa músicas e repertórios mantidos na sessão.
  A IA pública usa a OpenAI quando `AI_GUEST_ENABLED` está ativa e há uma
  chave no backend. As cotas de visitantes e os limites de entrada e saída
  ficam em `integrations.repertoire.guest` (AD-026). O limite de entrada
  inclui o prompt completo em UTF-8. O adaptador da API Responses usa
  JSON Schema para o roteiro, envia `store=false` e faz uma chamada sem
  ferramentas externas. O limite da chave complementa as cotas da aplicação.
  A exposição pública de contas por email depende de resolver o envio SMTP.
- Um GitFlow simplificado foi adotado para contribuição: branches de trabalho
  passam por branches `feature-*-test` baseadas em `develop` e QA no Render,
  depois entram em `develop` via PR com checks. Uma PR de promoção leva
  `develop` a `main`; GitHub Actions aciona produção após merge e checks. Ver
  `docs/github-flow.md`.
- Gmail SMTP é o provedor inicial de email. Host e credenciais ficam em
  variáveis de ambiente; Spring Boot é o cliente SMTP, não o servidor.

## Verificações para futuras mudanças de hospedagem e catálogo

- **Retomada após ociosidade.** Quando o ambiente suspender serviços ociosos,
  medir a primeira abertura da página e a primeira resposta da API pelo
  proxy. Se a hospedagem adotar serviços sempre ativos, retirar esse cenário
  dos critérios de publicação desse ambiente.
- **Recuperação após reinício ou deploy.** Mesmo em serviços sempre ativos,
  verificar se a página e a API voltam a responder após um reinício ou uma
  publicação. Registrar o tempo até o primeiro acesso funcional.
- **Associação após importação.** Se o provedor de metadados ou seu limite de
  requisições mudar, importar o mesmo TXT de referência antes e depois e
  comparar o tempo até concluir a fila. Conferir que a edição é liberada
  após associação ou busca concluída sem correspondência. Simular falha de
  conexão e validar a retomada pelos botões da página e do item.

## Regras de implementação

- Controllers traduzem HTTP para chamadas de serviços/casos de uso; regras de
  negócio não devem residir nos controllers.
- Inputs REST usam Java records com Bean Validation. Controllers respondem com
  `ResponseEntity`; convenções de API/JPA locais complementam estas regras.
- Manter segredos no backend, por ambiente/secret store. Não versionar segredos.
- Usar inglês para código/identificadores e português do Brasil para textos do
  produto. Não espalhar strings de apresentação fora do catálogo apropriado.
- Não adicionar logging, infraestrutura, bibliotecas ou abstrações sem
  necessidade concreta ou solicitação.
