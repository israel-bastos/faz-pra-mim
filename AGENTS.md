# Instruções do projeto Faz Pra Mim

## Contexto a consultar
- Comece por `docs/retomada.md` ao retomar o trabalho.
- Consulte `docs/produto.md` para comportamento e regras do produto.
- Consulte `docs/decisoes.md` para decisões confirmadas e pendências.
- Leia `docs/arquitetura.md` para decisões técnicas; identifique claramente propostas ainda não aprovadas.
- Leia documentos adicionais somente quando a tarefa depender deles.

## Regras permanentes
- Produto e interface em português do Brasil. Código, identificadores e commits em inglês. Todo texto apresentado ao usuário deve vir de um catálogo central de mensagens, inicialmente em português, para permitir adicionar outros idiomas sem alterar telas e regras de domínio.
- Faz Pra Mim é um produto e sistema próprios; não introduzir dependências nem regras de produto de sistemas externos sem decisão explícita.
- Uma conta corresponde a um artista solo ou banda. A biblioteca guarda suas músicas preparadas; repertórios são seleções feitas exclusivamente da biblioteca da conta.
- Importação de arquivos serve para incluir títulos na biblioteca, nunca para criar repertório. Não introduzir músicas externas na seleção gerada.
- Preservar escolhas manuais. Sugestões da IA devem ser identificáveis, corrigíveis e nunca substituir silenciosamente dados fornecidos.
- Não inventar fatos de músicas nem alegar precisão de duração sem dados suficientes. Métricas exatas devem ser calculadas no código/banco; IA pode interpretá-las.
- Manter credenciais no backend via variáveis de ambiente. Nunca expor segredos no cliente nem incluí-los em arquivos versionados.
- Usar a stack registrada em `docs/arquitetura.md`; não alterar linguagem, framework ou arquitetura sem registrar motivo e alinhar mudanças relevantes.
- Preferir soluções simples, síncronas e incrementais. Não adicionar infraestrutura, bibliotecas ou abstrações sem necessidade concreta.
- Executar decisões pequenas e reversíveis autonomamente. Esclarecer ambiguidades que alterem produto, dados, segurança, custo ou arquitetura.
- Manter documentação sem duplicação: regras do agente aqui; produto em `docs/produto.md`; decisões e pendências em `docs/decisoes.md`; arquitetura em `docs/arquitetura.md`; retomada curta em `docs/retomada.md`.
- Ao concluir uma etapa, atualizar a retomada. Relatar verificações realmente executadas e limitações; não afirmar que algo foi testado sem executar.

## Convenções de implementação
- Backend, código, identificadores, nomes de classes, métodos, variáveis, rotas e commits em inglês. Todo texto de apresentação (incluindo botões, mensagens, validações, acessibilidade e estados vazios) deve ser obtido por chave de catálogo central, cujo idioma disponível inicialmente é português do Brasil. Não espalhar strings de apresentação em telas, regras de domínio ou respostas técnicas; preparar o catálogo para futuros idiomas.
- Não usar Lombok; escrever construtores, getters e setters explicitamente quando necessários.
- Controllers traduzem HTTP para chamadas da camada de serviço/caso de uso e convertem o resultado para HTTP. Regras de negócio ficam na camada de serviço/caso de uso.
- Para copiar propriedades de um input record para uma entidade, usar `BeanUtils.copyProperties`.
- Não adicionar logging sem solicitação explícita.
- Quando uma etapa de implementação for autorizada, usar Test-Driven Development no ciclo red-green-refactor: escrever primeiro um teste que falha para a regra, implementar o mínimo para passar e refatorar mantendo o teste aprovado.
- Cobrir regras de domínio com testes isolados; casos de uso com dependências substituíveis; integrações externas em seus contratos; e dependências entre módulos com verificações arquiteturais após os limites serem definidos.

## Segurança
- Autenticação e autorização do backend usam Spring Security; a sessão usa access JWT e refresh token conforme ADR-003/004 e `docs/decisoes.md`.
- A conta do Faz Pra Mim representa o artista/banda e usa uma identidade compartilhada pelos integrantes. No escopo inicial, não criar identidades, papéis ou permissões individuais para membros.
- Na primeira versão, o cadastro e o login usam email e senha próprios. O cadastro do perfil coleta email, nome da banda ou nome artístico, localidade e telefone; a senha é credencial separada, com exatamente seis caracteres alfanuméricos, exigindo pelo menos uma letra e um número. Rejeitar sequências ascendentes/descendentes de três ou mais letras ou números, sem diferenciar caixa; caracteres repetidos são permitidos. Não limitar tentativas de login nesta versão. Armazenar a senha somente como hash. Exigir confirmação do email antes de liberar a biblioteca; após a confirmação, iniciar sessão automaticamente. Link de confirmação expira em 24 horas; reenvio pela tela de login invalida o anterior. Recuperação de senha por email usa link de uso único válido por 30 minutos; redefinição incrementa `credentialVersion`, revoga refresh tokens e invalida imediatamente todos os access JWTs. Ao alterar email, manter o atual ativo até confirmar o novo. Envio inicial via Gmail SMTP, integrado por Spring Boot e configurado por ambiente. O backend emite JWT próprio para a API. As contas da banda continuam compartilhadas no escopo inicial.
- Aplicar autorização no backend a cada recurso e operação, sempre no escopo da conta autenticada; não confiar em identificadores ou permissões enviados pelo cliente.
- Segredos e chaves de assinatura JWT permanecem no backend, configurados por ambiente/secret store; nunca incluí-los no cliente ou em arquivos versionados.
- A autenticação inicial é local por email e senha, sem provedor social. Consultar ADR-003/004 para o ciclo de vida da sessão; não reabrir essa decisão sem nova solicitação.

## Escopo atual
- Conta/acesso e biblioteca já têm implementação inicial em `backend/` e telas conectadas em `frontend/`; consulte `docs/retomada.md` antes de descrever o estado.
- Repertórios persistidos, histórico/métricas, geração por IA e integração MusicBrainz ainda não estão implementados. Só iniciar cada etapa quando ela for definida/autorizada, respeitando `docs/produto.md` e `docs/decisoes.md`.
- Não criar pipelines ou infraestrutura de CI/CD sem solicitação/autorização. Para tarefas de implementação autorizadas, aplicar TDD conforme as convenções acima.
- Documentos antigos podem registrar decisões superadas; `docs/decisoes.md` e ADRs aceitos mais recentes definem as decisões vigentes. Marcar claramente propostas e hipóteses.

## Uso de skills
Use automaticamente a skill correspondente quando o pedido se encaixar no escopo dela; não exija que o usuário a invoque primeiro. Leia o SKILL.md completo da skill selecionada e siga também suas exclusões.

- Para identificar subdomínios e bounded contexts, use domain-analysis.
- Para definir limites e dependências entre módulos, use modular-design-principles.
- Para agrupar componentes existentes por domínio, use domain-identification-grouping.
- Para modelar ou revisar entidades, value objects, agregados e regras de domínio, use tactical-ddd.
- Para mudanças em endpoints REST, controllers, records de entrada e exceções, use api-conventions em .codex/skills/api-conventions/SKILL.md.
- Para mudanças em entidades JPA, repositórios ou schema, use jpa-conventions em .codex/skills/jpa-conventions/SKILL.md. O projeto usa PostgreSQL em Docker, um schema único para as tabelas e migrations versionadas com Flyway para criar/evoluir a estrutura.
- Para explorar uma decisão arquitetural ainda aberta, use create-rfc; depois de decidida, use create-adr.

As skills api-conventions e jpa-conventions são locais do projeto em .codex/skills. As demais citadas acima são globais.

