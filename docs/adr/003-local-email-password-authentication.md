# ADR-003: Usar credenciais locais na primeira versão

- **Data**: 2026-11-19
- **Status**: Aceita
- **Decisor**: Israel Bastos
- **Tags**: autenticação, segurança, email

## Contexto e problema

O fluxo anterior com Google OIDC foi reconsiderado antes da implementação. A
primeira versão precisa permitir que a pessoa crie e acesse a conta diretamente
no Faz Pra Mim, mantendo uma conta compartilhada por artista ou banda.

## Fatores de decisão

- Permitir cadastro e acesso sem depender de um provedor externo de identidade.
- Confirmar posse do endereço de email antes de liberar a biblioteca.
- Permitir recuperar acesso quando a pessoa esquecer a senha.
- Manter a conta compartilhada pelos integrantes da banda.

## Opções consideradas

- Credenciais locais com email e senha.
- Google OpenID Connect com perfil local (ADR-002).
- Link ou código temporário por email sem senha.

## Decisão

Usar email e senha locais na primeira versão. O perfil contém email, nome da
banda ou nome artístico, localidade e telefone; a senha é uma credencial
separada, armazenada somente como hash. A senha terá exatamente seis caracteres
alfanuméricos, exigirá ao menos uma letra e um número, e rejeitará sequências
ascendentes ou descendentes de três ou mais letras ou dígitos, sem diferenciar
maiúsculas de minúsculas. Caracteres repetidos são permitidos. Não haverá limite
de tentativas de login nesta versão, conforme decisão do usuário.

Exigir confirmação de email antes de liberar a biblioteca. O link de confirmação
vence em 24 horas; o link de recuperação vence em 30 minutos; ambos são de uso
único. Reenvio pela tela de login invalida o link anterior. Confirmar o endereço
inicia a sessão automaticamente. Recuperar a senha revoga todas as sessões.
Alterar email mantém o endereço antigo ativo até confirmar o novo. O envio de
emails usa Gmail SMTP integrado via Spring Boot, com host e credenciais em
variáveis de ambiente.

## Consequências

- A pessoa não depende de uma identidade Google para criar ou compartilhar a
  conta da banda.
- O sistema passa a armazenar hashes de senha e a implementar confirmação e
  recuperação de email.
- O Gmail impõe limites de envio; trocar o SMTP futuramente precisa continuar
  possível por configuração.
- As senhas curtas e a ausência de limite de tentativas reduzem a resistência a
  tentativas automatizadas; essa escolha é explícita para a primeira versão.

## Referências

- Supersede [ADR-002: Usar Google OIDC no login da primeira versão](002-google-oidc-for-first-version-login.md).
- [Decisões do produto](../decisoes.md)
