# Conta e biblioteca persistente com frase: verificações

Build: `powershell.exe -Command "& 'C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd' -f backend/pom.xml -DskipTests compile"`; `npm run typecheck --prefix frontend`
Run S1 backend: `mvn -f backend/pom.xml -Dtest=AccountAuthenticationServiceTest test`
Plan: `.specs/features/account-library-pilot/plan.md`

## Checks

### S1 - Cadastrar conta e abrir biblioteca

**C1** - Cadastro válido cria a conta sem confirmação de email e emite cookies de sessão autenticada para a resposta (critério S1.1).
Proof: `mvn -f backend/pom.xml -Dtest=AccountAuthenticationServiceTest#registrationCreatesUnconfirmedAccountAndStartsSessionWithoutSendingEmail test`

**C2** - Cadastro válido não chama o serviço de envio de email (critério S1.2).
Proof: `mvn -f backend/pom.xml -Dtest=AccountAuthenticationServiceTest#registrationCreatesUnconfirmedAccountAndStartsSessionWithoutSendingEmail test`

**C3** - Frases de 30 e 300 caracteres após trim são aceitas; 29 e 301 são rejeitadas no cadastro (critério S1.3).
Proof: `mvn -f backend/pom.xml -Dtest=AccountAuthenticationServiceTest#registrationAcceptsTrimmedRecoveryPhrasesAtBothLimits test`
Proof: `mvn -f backend/pom.xml -Dtest=AccountAuthenticationServiceTest#registrationValidatesRecoveryPhraseBounds test`

**C4** - Tentativa de alterar o email falha e o email armazenado não muda (critério S1.4).
Proof: `mvn -f backend/pom.xml -Dtest=AccountAuthenticationServiceTest#rejectsEmailChange test`

## Coverage

| Set (size) | Member -> proof | Unproven |
| --- | --- | --- |
| Cadastro de frase (4 limites) | 29 C3 · 30 C3 · 300 C3 · 301 C3 | - |
| Modo de conta (1) | frase C1-C4 | - |
| Canais de envio no cadastro (1) | sem envio C2 | - |

## Swept

- validation: C3
- failure modes: C4
- idempotency: existing - duplicate email conflict remains covered by existing registration behavior
- authorization: n/a - registration is public; profile authorization is unchanged
- concurrency: existing - unique account email constraint remains in force
- data lifecycle: C1 - account retains email as unverified
- dependency failure: C2 - registration does not call mail
- state transitions: C1, C4
- observability: n/a - no logging requested

## Handoff

- **Settled mid-build:** S1; phrase registration is the only current flow; no email is sent.
- **Dispatched:** none
- **Boundary:** pending
- **Abandoned:** none
- **Walked:** none
