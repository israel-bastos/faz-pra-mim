# Frontend do Faz Pra Mim

Aplicação web em Next.js App Router e React, executada em Node.js. A página
inicial oferece uso gratuito sem conta; músicas e roteiro ficam apenas no estado
da página e se perdem ao recarregar ou fechar.

## Executar localmente

Requer Node.js 20.9 ou superior. Na pasta `frontend/`:

```powershell
npm ci
$env:BACKEND_URL = "http://localhost:8080"
npm run dev
```

O navegador chama `/api/*` na mesma origem, e o servidor Next.js encaminha as
requisições para Spring Boot usando `BACKEND_URL`. Essa variável é exclusiva do
servidor e não deve conter credenciais ou chaves de provedores. Se não for
definida, o proxy usa `http://localhost:8080`.

## Validar e construir

```powershell
npm run typecheck
npm test
npm run lint
npm run build
npm start
```

`npm run build` cria a aplicação Next para Node; `npm start` inicia o servidor
de produção localmente.

## Rotas

- `/`: biblioteca e roteiro temporários para visitantes, incluindo importação
  TXT/CSV, pesquisa de metadados, sugestão por IA e impressão em PDF.
- Rotas de conta permanecem separadas da navegação pública.
- `/demo` retorna 404; o protótipo Expo não faz parte da experiência pública.

Todo texto apresentado ao público vem do catálogo em `src/i18n/pt-BR.ts`.
