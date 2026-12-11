import { defineConfig } from 'eslint/config';
import nextVitals from 'eslint-config-next/core-web-vitals';

export default defineConfig([
  ...nextVitals,
  { ignores: [
    '.expo/**', '.next/**', 'dist/**', 'node_modules/**',
    'src/app/_layout.tsx', 'src/app/index.tsx', 'src/app/login.tsx',
    'src/app/register.tsx', 'src/app/profile.tsx', 'src/app/library.tsx',
    'src/app/password-reset.tsx', 'src/app/email-confirmation.tsx',
    'src/app/demo.tsx', 'src/components/account-ui.tsx',
  ] },
]);
