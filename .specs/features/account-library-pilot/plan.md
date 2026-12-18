# Conta e biblioteca persistente com recuperação por frase

**Approved**: 2026-12-18 - user: "Eu aprovo o plano, pode passar pelo validador."

## Problem

Quem importa muitas músicas precisa reencontrar a biblioteca ao voltar. O cadastro, o acesso e a recuperação de senha usam uma frase de recuperação, sem depender de envio de e-mail ou SMS, devido ao custo. O backend já tem contas, sessões, persistência de músicas e recuperação por link. A experiência autenticada em Next.js precisa cobrir a importação e a consulta da biblioteca.

## Shape

```mermaid
flowchart LR
  A[Cadastro com frase de recuperação (existing)] --> B[Conta com e-mail não verificado]
  B --> C[Sessão autenticada]
  C --> D[Importar TXT e consultar biblioteca (existing)]
  D --> E[(PostgreSQL)]
  F[Esqueci minha senha (existing)] --> G[Verificar frase e limite]
  G --> H[Redefinir senha e revogar sessões (existing)]
  H --> I[Entrar novamente (existing)]
```

O fluxo vigente usa sempre a frase de recuperação para cadastro e redefinição de senha. O cadastro cria uma sessão imediatamente sem enviar email. A confirmação e recuperação por email existentes deixam de fazer parte da jornada atual; uma eventual volta a email será decidida e planejada separadamente. A recuperação pela frase usa a mesma operação de redefinição que já revoga as sessões.

### Changes underneath

O serviço de autenticação usa sempre a frase para cadastro e recuperação. A biblioteca Next.js usa as operações de música existentes.

```mermaid
erDiagram
    ACCOUNT ||--|| CREDENTIAL : possui
    ACCOUNT ||--o| RECOVERY_PHRASE : configura
    ACCOUNT ||--o{ REFRESH_SESSION : inicia
    ACCOUNT ||--o{ EMAIL_TOKEN : recebe
    ACCOUNT ||--o{ SONG : guarda
```

New: RECOVERY_PHRASE e RECOVERY_ATTEMPT, com vínculo da frase à conta.

## Surface

| Route | In | Out | Status | Who |
| --- | --- | --- | --- | --- |
| Entrada pública | Conforme jornada | Links para cadastro e login. A experiência anônima continua acessível. | 200 | Public |
| Cadastro | Conforme jornada | Coletar os dados atuais e a resposta à pergunta fixa do catálogo em português “Qual é a sua frase de recuperação?”. Orientar a banda a inventar e guardar uma frase de 30 a 300 caracteres, inclusive. Criar a conta, iniciar sessão e abrir a biblioteca. | 201, 400, 409 | Public |
| Login | Conforme jornada | Exibir “Esqueci minha senha” desde a primeira visita. | 200, 401 | Public |
| Recuperação | Conforme jornada | Exibir a mesma pergunta para todos. Enviar identificador, frase e nova senha juntos em uma única operação, sem enviar email. Usar uma mensagem genérica para conta inexistente ou frase incorreta. | 204, 400, 429 | Public |
| Perfil | Conforme jornada | Manter o e-mail como identificador e suspender a troca de endereço na interface e na API, pois não há confirmação por email na jornada vigente. | 200, 401, 403 | Conta autenticada |
| Biblioteca | Conforme jornada | Usar a sessão e os endpoints existentes para importar TXT e listar as músicas da conta no Next.js. | 200, 401 | Conta autenticada |

## Landing

- Aplicar uma migration Flyway aditiva para associar o hash da frase à conta e persistir o limite de tentativas. Manter os registros e tokens de e-mail existentes.
- Aplicar o limite no backend antes de verificar o hash. Usar um contador compartilhado no PostgreSQL e atualização atômica para cobrir chamadas paralelas, a partir do identificador normalizado e da origem. Armazenar a frase apenas em hash com sal e custo adequado.
- Contas pendentes anteriores sem frase não recebem acesso automático. Contas recém-cadastradas guardam a frase em hash e podem iniciar sessão sem confirmar o email.
- Uma eventual migração futura para confirmação ou recuperação por email será desenhada separadamente. A biblioteca deve permanecer vinculada ao ID da conta.

## Criteria

### S1: Cadastrar conta e abrir biblioteca (P1)

1. Quando o cadastro válido for concluído, a sessão autenticada abre a biblioteca e o e-mail consta como não verificado.
2. Quando o cadastro for concluído, o serviço de envio recebe zero chamadas.
3. No cadastro e na recuperação, o backend aceita frases com 30 ou 300 caracteres e rejeita frases com 29 ou 301, após remover os espaços nas extremidades.
4. Quando o frontend chamar a troca de e-mail diretamente, a operação será rejeitada e o endereço persistido permanecerá igual.

### S2: Recuperar acesso (P1)

5. Quando a tela de login abrir, “Esqueci minha senha” estará disponível com zero tentativas de login.
6. Quando a frase correta e uma nova senha válida forem enviadas, a senha nova permitirá login, a anterior será rejeitada e os access JWTs e refresh tokens anteriores perderão validade.
7. Para um e-mail inexistente e para uma conta com uma frase incorreta, a API devolverá o mesmo status e corpo de erro.
8. Após três falhas para o mesmo identificador em quinze minutos, a tentativa seguinte será bloqueada até o fim da janela, inclusive se vier de outra origem. O limite por origem bloqueará a 21ª tentativa em quinze minutos, inclusive com outro identificador.
9. Quando a redefinição for concluída, o serviço de envio recebe zero chamadas.
10. Se a pessoa esquecer a senha e a frase, a conta e a biblioteca continuam salvas e o e-mail permanece reservado à conta original. Um cadastro com o mesmo endereço é rejeitado e outro e-mail pode criar uma conta separada. Não há recuperação assistida nesta versão.

### S3: Reencontrar músicas depois de voltar (P1)

11. Depois de importar dois arquivos TXT de teste, cada um com 50 títulos válidos e distintos, sair e entrar em outro navegador, a conta encontrará os 100 títulos listados. (Cada upload respeita o limite vigente de 50 linhas.)
12. Quando outra conta consultar sua biblioteca após essa importação, nenhum dos 100 títulos da primeira conta estará disponível para ela.

### S4: Validar a recuperação por frase e a continuidade da conta (P1)

13. Em QA, executar cadastro, importação, novo login e recuperação no ambiente hospedado, com zero envios.
14. Cadastro e recuperação no ambiente de QA fazem zero envios de email.
15. A biblioteca permanece vinculada ao mesmo ID de conta durante as validações da jornada.

## Out of scope

Contratação de mensageria, integração com a API do Gmail, automação de deploy, autenticação social e portabilidade completa do planejador e do histórico autenticados.

## Assumptions

Decisões vigentes: a frase de recuperação é obrigatória; limite inicial de três erros por identificador e vinte tentativas por origem em quinze minutos; frase de 30 a 300 caracteres após remover espaços nas extremidades; acentos são preservados. Não há alternância de ambiente entre email e frase. Implementação no ciclo red-green-refactor, com testes de serviço e integração e verificação da jornada em QA.

**Open questions:** none - decisões da jornada por frase registradas acima.

## Differences from the source

O cadastro sempre pede uma frase de recuperação e inicia sessão sem confirmação ou envio de email. Login permanece por email e senha; a frase é usada para redefinir senha. Troca de email fica suspensa. Uma solução por email poderá ser planejada separadamente se custo e produto permitirem.

## Sources

- Conversa de 18/12/2026 sobre cadastro, recuperação e continuidade da integração por e-mail.
- [Produto](../../../docs/produto.md), [decisões](../../../docs/decisoes.md), [arquitetura](../../../docs/arquitetura.md) e [retomada](../../../docs/retomada.md).
- [Serviço atual de autenticação](../../../backend/src/main/java/com/fazpramim/account/application/AccountAuthenticationService.java).
