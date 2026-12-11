# Primeiro esboço visual

## Direção
Tema claro, fundo branco esverdeado, cartões brancos, bordas leves e destaque verde discreto. Nome provisório: "repertório.".

Formulário à esquerda e prévia à direita em telas largas; uma coluna abaixo de 1040 px. Controles menores reorganizados abaixo de 600 px.

## Implementado
- Tela única React Native/Expo com TypeScript e estado local.
- Dados demonstrativos em quatro momentos: Início, Meio, Pré-intervalo e Final.
- Adição manual, colagem de lista, remoção e troca de classificação por seletor.
- Seleção de arquivo e importação TXT simples com uma música por linha.
- Duração desejada, aviso de intervalo e notas opcionais.
- Geração local dos blocos existentes, identificada como demonstração sem IA.
- Exportação TXT/MD e impressão do navegador para PDF.
- Estilo inicial com StyleSheet do React Native. Integração Tailwind/NativeWind ainda não introduzida.

## Limites do protótipo
Esta tela continua sem IA, integração com backend, persistência de repertório,
leitura CSV/XLS/PDF, cálculo musical real ou preenchimento automático do tempo
do show. O backend separado já implementa conta/acesso e biblioteca; a tela
`/demo` não usa esses endpoints.

A seleção de CSV/XLS/PDF avisa que a leitura será feita em etapa futura. As
durações de exemplo não representam metadados verificados das músicas. O
protótipo tem quatro momentos visuais; o produto especifica cinco: Início,
Meio, Pré-intervalo, Pós-intervalo e Final.

## Visualização
Executar preview.ps1 na raiz ou npm run web em frontend/.
A automação visual do navegador ficou indisponível nesta sessão por não conseguir confirmar a URL da janela. Não há aprovação visual nem verificação em aparelho físico registrada.

## Verificações realizadas
- TypeScript: tsc --noEmit concluído sem erros após a instalação dos módulos.
- Compilação web: expo export --platform web --output-dir dist concluída.
- Prévia local iniciada em http://localhost:8081; index.html e bundle JavaScript responderam HTTP 200.
- Navegação/interação e aparência em navegador não verificadas por automação nesta rodada; avaliação visual pendente do usuário.
