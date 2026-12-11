import type { Metadata } from 'next';
import './globals.css';

export const metadata: Metadata = {
  title: 'Faz Pra Mim',
  description: 'Prepare o repertório do seu próximo show.',
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="pt-BR"><body>{children}</body></html>;
}
