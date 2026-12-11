# Produto

## Identidade
Faz Pra Mim é uma aplicação web independente para artistas solo e bandas planejarem repertórios. Uma conta representa exatamente um artista solo ou uma banda (1:1). O perfil contém email, nome da banda ou nome artístico, localidade e telefone. Na primeira versão, a pessoa cria a conta com email e senha próprios; a senha tem exatamente seis caracteres ASCII alfanuméricos, exige ao menos uma letra e um número, e rejeita sequências ascendentes/descendentes de três ou mais caracteres, sem diferenciar maiúsculas de minúsculas. Repetições são permitidas. O email precisa ser confirmado antes de acessar a biblioteca, e a recuperação de senha é feita por email. Após confirmar o endereço, a aplicação inicia a sessão automaticamente. A senha é armazenada somente como hash; redefini-la encerra imediatamente todas as sessões da conta. O backend usa Spring Security e emite JWT para as chamadas da API. O envio inicial de mensagens usa SMTP do Gmail, configurado no ambiente. Ao trocar o email, o endereço atual segue ativo até a confirmação do novo. Os integrantes compartilham a conta Faz Pra Mim, sem papéis individuais no escopo inicial.

## Primeiro lançamento gratuito sem conta

O primeiro lançamento público abre diretamente o Faz Pra Mim, sem exigir login
ou cadastro. O visitante pode adicionar músicas manualmente, importar uma lista
TXT no formato CSV de duas colunas já definido, e pesquisar correspondências no
MusicBrainz para músicas que ele próprio incluiu. A busca externa só enriquece
esses títulos; não inclui músicas do catálogo externo na biblioteca nem no
roteiro.

Depois de preparar a biblioteca temporária, o visitante pode pesquisar e
selecionar músicas dela para montar um repertório manualmente, ou pedir uma
sugestão à IA. A sugestão pode ser revisada e ajustada durante a sessão. O
roteiro pode ser impresso pelo navegador para salvar em PDF.
Na impressão e no PDF, os títulos das músicas usam inicial maiúscula em todas
as palavras, incluindo artigos e preposições (por exemplo, “Smoke On The Water”).
A formatação da saída preserva acentos e pontuação; os títulos da biblioteca
continuam com os valores informados ou associados, conforme AD-019.

Na jornada pública, música não encontrada exibe X sem ação de repetir e orienta
edição manual. Falhas na consulta permitem nova tentativa; associação sem
duração recebe aviso para preenchimento manual. Duração informada pelo usuário
prevalece; dados da busca só complementam a consulta da mesma gravação.
Inclusão, edição, filtro manual e contexto da IA oferecem o catálogo completo
de gêneros. O roteiro aceita logo opcional PNG, JPEG ou WebP de até 2 MB,
exibida em até 34 × 17 mm no topo da impressão, preservando a proporção.
A logo fica somente na sessão, sem upload. A janela de impressão também
orienta desativar cabeçalhos e rodapés do navegador se necessário.

O modo gratuito não pede conta, não grava músicas, rascunhos, repertórios,
ocorrências ou métricas no banco. Os dados ficam somente na memória da página e
se perdem ao recarregá-la ou fechá-la. Métricas como **Toda hora** e **Faz
tempo** não fazem parte deste modo. Para gerar uma sugestão, títulos, artistas,
durações e opções do show são enviados pelo backend ao provedor de IA; o Faz Pra
Mim não persiste esses dados. O modo gratuito usa apenas o provedor e a
configuração atualmente existentes; planos pagos ou seleção de provedores por
plano ficam fora desta etapa.

As telas e fluxos de conta já implementados devem ser preservados no código,
mas não aparecem como links ou etapas do fluxo público gratuito. A futura
integração com o SaaS Nossa Banda e qualquer oferta paga serão planejadas em
etapas próprias.

## Conceitos
- **Biblioteca de músicas:** todas as músicas que o artista/banda tem preparadas para tocar. Importar títulos alimenta a biblioteca, não gera automaticamente um repertório.
- **Repertório:** seleção ordenada de músicas da biblioteca, planejada para um show e guardada no histórico.

## Fluxo principal
1. Cadastrar conta com email, senha, nome da banda ou nome artístico, localidade e telefone. Confirmar o email pelo link enviado antes do acesso à biblioteca; após a confirmação, iniciar a sessão automaticamente.
2. Construir a biblioteca adicionando títulos manualmente ou importando um TXT. Cada linha não vazia representa uma música no formato `título, artista`; o limite inicial é de 50 linhas não vazias por upload e não se ajusta automaticamente conforme a demora da busca. A biblioteca não tem limite total definido. Importação somente inclui músicas na biblioteca, nunca cria repertório.
3. Remover duplicatas de mesmo título dentro do arquivo e da biblioteca sem alterar registros existentes. A interface mostra somente uma confirmação genérica de conclusão, sem lista ou contagem de duplicatas (AD-002).
4. Buscar automaticamente no MusicBrainz as músicas existentes sem MBID ao abrir a biblioteca, além das músicas adicionadas manualmente/importadas e daquelas cujo título ou artista for alterado. Vincular a primeira gravação retornada cujo título e artista correspondam após normalizar caixa, acentos, espaços e pontuação. Para músicas importadas por TXT, usar título e artista exatamente como retornados pelo MusicBrainz quando houver correspondência; sem correspondência, manter como o cliente informou no arquivo. Uma correção manual posterior de título ou artista passa a prevalecer. Músicas adicionadas manualmente preservam seus nomes ao vincular. Guardar o MBID vinculado. A busca e o lookup respeitam pelo menos uma requisição por segundo; 50 vínculos podem levar cerca de dois minutos, sem contar latência.
5. Se uma música não tiver correspondência exata, não aplicar metadados nem MBID. Mantê-la na biblioteca e mostrar as músicas não encontradas juntas em um modal. Se o MusicBrainz estiver indisponível, mostrar o erro e permitir retomar a fila. Música sem duração permanece na biblioteca; ao usá-la, avisar que o cálculo do tempo ficará impreciso.
6. Para planejar um show, escolher a duração de 1, 2 ou 3 horas, o gênero ou estilo do show, como rock, pagode ou samba, e a quantidade de sets, de 1 a 3. Cada set depois do primeiro representa a retomada após um intervalo; os descansos ficam fora do tempo tocado. Subgêneros podem ser acrescentados futuramente.
7. No modo manual, classificar as músicas da biblioteca por momento do show antes de adicioná-las ao roteiro. No modo IA, usar um rascunho separado do manual. Enviar ao Gemini a duração, o gênero/estilo, a quantidade de sets e todas as músicas da biblioteca da conta identificadas por título e artista, incluindo a duração em segundos quando conhecida e `null` quando desconhecida. A IA pode usar busca externa para apoiar a organização, mas só pode organizar músicas da biblioteca. Ela escolhe as faixas adequadas à duração e devolve o roteiro em momentos, ordem e sets, no formato padrão da aplicação, sem explicações sobre as escolhas. Durações ausentes não podem ser inventadas e o tempo total é aproximado. As classificações sugeridas pertencem somente ao rascunho da IA e não alteram classificações da biblioteca nem o rascunho manual.
8. Revisar e ajustar o roteiro no rascunho correspondente. Ao salvar, registrar um repertório com título obrigatório definido pelo usuário, de até 100 caracteres, e abrir o roteiro completo, agrupado por set, para acompanhar o show; oferecer impressão pelo navegador para salvar em PDF. Repertórios salvos podem ser editados e excluídos pelo usuário. A edição permite alterar o título, reordenar músicas dentro do set e substituir uma música por outra da mesma classificação, sem alterar sets ou momentos; o total pode ultrapassar a duração pretendida originalmente. Duração, sets, momentos, gênero, intenção e notas ficam como foram salvos. A seção Biblioteca dá acesso aos repertórios salvos, com data, duração e gênero. Criar um repertório gera uma ocorrência para métricas, inferindo que suas músicas foram tocadas. Editar o repertório não altera sua ocorrência original nem cria outra. Excluir um repertório remove sua visualização e conteúdo operacional, mas preserva os dados da ocorrência para métricas.

## Planejamento manual do show

- A conta mantém rascunhos independentes para o planejamento manual e para a sugestão da IA; um não altera o outro. Ambos são salvos automaticamente e sobrevivem a um refresh. A classificação manual de cada música é persistida na biblioteca; a classificação sugerida pela IA é persistida somente no item do rascunho de IA e no snapshot correspondente.
- Cada repertório salvo exige título definido pelo usuário, limitado a 100 caracteres. O usuário pode alterar o título, reordenar músicas dentro de seus sets e substituir uma música por outra da mesma classificação. A substituição preserva set e momento; não há validação contra a duração pretendida originalmente. Os demais dados do show não são editáveis após salvar. A exclusão remove o conteúdo operacional da visualização, mas mantém os dados históricos necessários às métricas no banco. Repertórios de teste salvos antes desta regra serão removidos na reinicialização da base pré-lançamento.
- Excluir uma música da biblioteca remove sua seleção do rascunho. Snapshots preservam os dados copiados e não são alterados por correções ou exclusões posteriores na biblioteca.

- A duração do show usa as opções de 1, 2 ou 3 horas e representa somente o tempo tocado; os descansos ficam fora desse total.
- A banda escolhe diretamente 1, 2 ou 3 sets. Um set não tem intervalo; cada set seguinte representa a retomada após um intervalo.
- Em um único set, os momentos disponíveis são Início, Meio e Final. Em mais de um set, o primeiro usa Início, Meio e Pré-intervalo; sets intermediários usam Pós-intervalo, Meio e Pré-intervalo; o último usa Pós-intervalo, Meio e Final. Assim, o primeiro set nunca contém músicas classificadas como Pós-intervalo.
- O gênero/estilo do show é escolhido em uma lista fornecida pelo backend, sem digitação livre. O catálogo persiste strings e contém MPB, Pagode, Pop Rock, Rock, Samba e Sertanejo, apresentados em ordem alfabética (AD-017).
- A banda monta o repertório de trabalho escolhendo músicas já classificadas da própria biblioteca. A ação **Adicionar** na biblioteca inclui a faixa na folha em construção; nela, a banda escolhe um set compatível com o momento classificado, pode remover faixas e ajustar a ordem. A seleção manual filtra as músicas da biblioteca por gênero e sugere correspondências conforme a pessoa digita título ou artista. Esse filtro de origem não é configuração do gênero do show.

## Sugestão com IA

- O rascunho da IA é independente do rascunho manual e das classificações salvas
  nas músicas da biblioteca.
- A solicitação ao Gemini inclui duração, gênero ou estilo, quantidade de sets e
  todas as músicas da biblioteca da conta, identificadas por título e artista,
  com duração em segundos quando conhecida (`null` quando ausente). A IA escolhe
  um subconjunto adequado ao show, pode usar busca externa para relacionar as
  músicas, mas não pode incluir faixas fora da biblioteca nem inventar duração.
- Antes da geração, a soma das durações conhecidas da biblioteca deve cobrir a
  duração selecionada do show; faixas sem duração cadastrada não contam para
  essa capacidade. A sugestão só é aceita se as durações conhecidas das faixas
  selecionadas também cobrirem o tempo escolhido. Se a biblioteca não tiver
  capacidade, a chamada à IA não é feita; se a sugestão vier curta, ela não é
  salva e o rascunho anterior é preservado. A duração escolhida é um mínimo;
  não há limite superior de diferença nesta regra.
- A resposta organiza as músicas por momento do show, ordem e set, usando o
  formato padrão de roteiro da aplicação. A interface apresenta o roteiro sem
  explicações sobre as escolhas.
- As classificações geradas ficam no rascunho da IA. Elas não alteram a
  classificação manual de uma música nem o rascunho manual.
- Exemplo: se a banda classificou **Tempo Perdido** como Início e a IA a colocou
  como Final, a biblioteca continua exibindo Início; o roteiro de IA e seu
  snapshot exibem Final.
- Salvar a sugestão cria uma ocorrência imutável no histórico, que alimenta as
  métricas e mantém as músicas originais mesmo se o repertório for editado.
## Classificações
Os momentos de show são **Início, Meio, Pré-intervalo, Pós-intervalo e Final**. No modo manual, a banda classifica as músicas da biblioteca. No modo IA, a classificação é sugerida para o roteiro e permanece corrigível no rascunho da IA. Nenhuma classificação sugerida altera a classificação manual salva na biblioteca.

No modo manual, cada música da biblioteca pode receber uma classificação definida pela banda sobre o momento em que costuma funcionar no show. Essa classificação orienta a montagem manual e não inclui a música automaticamente em um repertório. No modo IA, a classificação é sugerida para aquele roteiro e permanece no rascunho da IA; não substitui a classificação manual salva na biblioteca.

Cada música pode pertencer a uma única categoria principal de gênero do catálogo. Na montagem manual, a pessoa pode filtrar a biblioteca por essa categoria; a digitação do título ou artista sugere músicas correspondentes da biblioteca filtrada. O gênero usado como contexto para a sugestão por IA continua na seção de sugestão.

## Histórico e métricas
- Criar um repertório gera uma ocorrência, inferindo que as músicas nele foram tocadas. Editar o repertório mantém intacta a ocorrência do primeiro salvamento e não cria outra. Excluir remove o conteúdo operacional da visualização e preserva os dados da ocorrência. Consultar ou copiar não cria ocorrências.
- Calcular sobre todo o histórico a frequência de aparições, a última aparição, a periodicidade média em dias entre aparições (quando houver pelo menos duas), e as músicas e artistas com maior ou menor rodízio. Um artista conta uma aparição por repertório se ao menos uma música dele estiver presente; a quantidade de músicas por artista conta faixas distintas da biblioteca atual.
- A área **Toda hora** lista músicas e artistas com cinco ou mais aparições. A área **Faz tempo** ordena músicas e artistas pela ausência mais longa; os que nunca apareceram vêm primeiro.
- Para agrupar artistas nas métricas, ignorar diferenças de caixa e espaços externos ou repetidos; preservar acentos e pontuação. A apresentação mantém os nomes originais cadastrados.
- Alertar quando uma música alcançar sua quinta ocorrência.
- Datas e contagens devem ser calculadas no código/banco; a IA pode interpretar padrões e apoiar sugestões.
- Usar os registros para comparar frequência e periodicidade de músicas e artistas com o conjunto da biblioteca.

## Arquivos e resultado
- TXT é o formato inicial: uma música por linha não vazia, com título e artista separados por vírgula. O limite é de 50 linhas não vazias por upload e não se ajusta automaticamente conforme a busca de metadados; não há limite total para a biblioteca. MD, XLS e CSV são formatos desejados, mas seus layouts e o suporte a PDF/OCR precisam ser decididos.
- Exportação/visualização do repertório deve mostrar sequência e notas. PDF/TXT/MD foram formatos considerados; confirmar prioridade da primeira versão.
- Usar somente músicas da biblioteca; não inventar faixas nem substituir escolhas manuais.
- Duração por set é aproximada; explicar dados ausentes e não prometer precisão sem durações suficientes.

## Fora da primeira etapa
Preferências avançadas de estilo, assinatura, administração, áudio, letras, streaming e aplicativo de loja ficam fora da primeira etapa. Se o Organiza Banda for construído, a intenção é oferecer o Faz Pra Mim como funcionalidade dentro da plataforma, exibindo sua interface e integrando o acesso por autenticação; a solução técnica ainda não foi definida. O Gemini foi escolhido para a sugestão por IA; o modelo padrão é `gemini-3.5-flash-lite` e pode ser configurado por ambiente. A rota de protótipo `/demo` é apenas visual, sem conta, integração com backend, persistência ou IA; conta/acesso e biblioteca existem separadamente na aplicação.

## Direção de interface
Interface clara, simples e responsiva, acessível em celular e computador, com pouco ruído visual, campos e ações bem identificados. A jornada pública usa Tailwind CSS e visual claro e minimalista, com a Apple como referência, conforme AD-016. No celular, duas abas na mesma página, Músicas e Repertório, dão acesso direto às ações, sem etapas obrigatórias. Preservar os fluxos funcionais; a interface não depende do protótipo `/demo`. Preservar os dados durante correções e tentativas após erros. A apresentação será em português do Brasil. Todo texto exibido pelo produto (rótulos, botões, mensagens, validações, acessibilidade e estados da interface) será obtido de um catálogo central, atualmente com português do Brasil, para permitir adicionar outros idiomas sem reescrever as telas e regras de domínio. Código e implementação do backend permanecem em inglês. Conteúdo fornecido pelo usuário, como nomes de artistas, títulos de músicas e notas, não é traduzido automaticamente.

Ao editar uma música na biblioteca, abrir imediatamente um modal sobre a tela atual
com os campos de edição, sem exigir que a pessoa role até o formulário no topo.
Implementado conforme AD-012.

