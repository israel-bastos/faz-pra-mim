# ADR-004: Revogar sessões imediatamente após redefinição de senha

- **Data**: 2026-11-19
- **Status**: Aceita
- **Decisor**: Israel Bastos
- **Tags**: autenticação, segurança, sessão

## Contexto e problema

O access token da API é um JWT com validade de 15 minutos. Em um logout normal,
o token já emitido pode continuar válido até expirar. Após redefinir uma senha,
o usuário decidiu revogar todas as sessões e não manter esse período residual.

## Fatores de decisão

- Encerrar imediatamente todos os acessos emitidos antes da redefinição.
- Manter a validade residual atual dos access tokens após logout normal.
- Evitar uma lista individual de JWTs bloqueados.

## Opções consideradas

- Aceitar validade residual de até 15 minutos após redefinição.
- Manter uma versão de credencial por conta e incluí-la nos JWTs.
- Persistir e consultar uma lista de bloqueio por JWT.

## Decisão

Ao redefinir a senha, atualizar o hash, incrementar `credentialVersion` da conta
e revogar todos os refresh tokens. Cada access JWT inclui a versão da credencial
vigente quando foi emitido. A API compara essa versão com a versão atual antes
de autorizar a requisição; tokens com versão anterior são rejeitados
imediatamente. A pessoa precisa entrar novamente com a nova senha.

Logout normal continua revogando somente o refresh token da sessão e limpando
os cookies. O access JWT associado pode permanecer aceito por até 15 minutos,
conforme a decisão existente.

## Consequências

- Senhas redefinidas encerram todos os acessos, inclusive JWTs já emitidos.
- A API consulta a versão de credencial atual para validar cada access JWT.
- A decisão evita armazenar uma lista de bloqueio de tokens individuais.

## Referências

- [ADR-003: Usar credenciais locais na primeira versão](003-local-email-password-authentication.md)
