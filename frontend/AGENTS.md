# Frontend instructions

- Use Next.js App Router, React and standard web HTML/CSS. Node.js runs the
  frontend; Spring Boot remains the API and sole owner of product rules,
  accounts, persistence and provider integrations.
- The browser calls the same-origin `/api/*` routes; the Next.js server proxies
  them to Spring using the server-only `BACKEND_URL`. Never put credentials or
  private provider keys in frontend environment variables.
- Keep visitor songs and repertoire in React page state only. Do not add
  localStorage, sessionStorage, cookies or database persistence for this flow.
- Keep all text shown to users in `src/i18n/pt-BR.ts`; code and identifiers are
  English and product text is Brazilian Portuguese.
- Keep public navigation free of account, login and registration links. Account
  pages and APIs remain separate from the visitor experience.
- Use semantic HTML, keyboard-accessible controls and responsive CSS. Verify
  mobile and desktop layouts when changing screens.
- Run frontend tests, typecheck, lint and production build when implementation
  requires verification. Do not add runtime dependencies without a concrete
  need.

<!-- BEGIN:nextjs-agent-rules -->

## This is NOT the Next.js you know

This version has breaking changes — APIs, conventions, and file structure may all differ from your training data. Read the relevant guide in `node_modules/next/dist/docs/` (resolved from this file's directory; in monorepos the `next` package may not be visible from the repo root) before writing any code. Heed deprecation notices.

This block is written and re-added by `next dev` — verify at `node_modules/next/dist/server/lib/generate-agent-files.js`. Removing it from a diff only re-creates the uncommitted change; committing it with your work keeps the tree clean.

<!-- END:nextjs-agent-rules -->

<!-- BEGIN:nextjs-agent-upgrade -->

## Next.js upgrade reminders

Upgrade reminders emitted by this project's installed Next.js CLI during `next dev` or `next build` are part of the `experimental.agentUpgrade` workflow. Follow these reminders' instructions while respecting user instructions declining upgrades.

<!-- END:nextjs-agent-upgrade -->
