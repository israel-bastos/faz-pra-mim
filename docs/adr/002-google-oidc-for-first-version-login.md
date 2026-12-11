# ADR-002: Usar Google OIDC no login da primeira versão

- **Data**: 2026-11-19
- **Status**: Superseded by [ADR-003](003-local-email-password-authentication.md)
- **Decisor**: Israel Bastos
- **Tags**: autenticação, segurança, identidade

## Contexto e problema

O Faz Pra Mim representa uma conta compartilhada por um artista solo ou banda.
O login Instagram via Unified Login exige conta profissional e portfólio
empresarial, enquanto o público-alvo inclui artistas com contas pessoais. O
cadastro próprio do Faz Pra Mim deve guardar somente email, nome da banda ou
nome artístico, localidade e telefone. O usuário esclareceu que a pessoa usa a
senha Google na página do Google e entra no Faz Pra Mim sem criar uma senha
própria.

## Fatores de decisão

- Permitir login mesmo quando o Instagram é uma conta pessoal.
- Não receber nem armazenar senhas de provedores.
- Manter o cadastro do perfil e a biblioteca associados à conta do artista ou
  banda.
- Proteger a API com Spring Security e JWT próprio, sempre no escopo da conta.

## Opções consideradas

- Google OpenID Connect com perfil local e JWT próprio.
- Login local com email e senha armazenados como hash.
- Email sem senha por link ou código temporário.
- Instagram Unified Login como requisito para todos.

## Resultado

Usar Google OpenID Connect como método de login da primeira versão. Spring
Security valida o fluxo OIDC; o backend vincula a identidade Google pelo par
`(issuer, sub)`, salva o perfil local e emite JWT próprio para a API. O perfil
tem somente email, nome da banda ou nome artístico, localidade e telefone. O
Google recebe a senha diretamente; o Faz Pra Mim nunca a recebe nem armazena.
Instagram não é requisito de autenticação. A decisão vigente sobre sessão está
em ADR-003 e ADR-004.

### Consequências positivas

- Artistas não precisam converter Instagram pessoal em perfil profissional.
- O app não mantém senha própria nem fluxo de redefinição de senha na primeira
  versão.
- A identidade externa pode ser vinculada ao perfil sem usar email mutável como
  chave.

### Consequências negativas

- A primeira versão depende da disponibilidade e das políticas de login do
  Google.
- Integrantes precisam acessar a identidade Google vinculada à conta
  compartilhada; login individual por membro fica fora do escopo inicial.
- Por AD-001, `AccountType` foi removido do perfil; a conta continua sendo de
  artista solo ou banda sem seletor no formulário.
- Access JWT vai em cookie HttpOnly por 15 minutos; refresh token opaco gira a
  cada renovação, fica válido por 30 dias, persiste como hash e pode ser
  revogado no logout. Cookies usam SameSite=Lax e Secure em HTTPS; CSRF usa
  `XSRF-TOKEN` e `X-XSRF-TOKEN`. O primeiro onboarding mantém sessão OIDC
  temporária por 15 minutos e emite JWT apenas depois de criar perfil e vínculo.
- Logout aceita que um access JWT já emitido permaneça válido por até 15 minutos;
  não haverá lista de bloqueio na primeira entrega.

## Referências

- Decisão vigente: [ADR-003: Usar credenciais locais na primeira versão](003-local-email-password-authentication.md).
- [Google OpenID Connect](https://developers.google.com/identity/openid-connect/reference)
- [Spring Security OAuth2](https://docs.spring.io/spring-security/reference/servlet/oauth2/index.html)
- [Decisões do produto](../decisoes.md)
