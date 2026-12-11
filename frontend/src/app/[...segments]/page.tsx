import { notFound } from 'next/navigation';
import AccountRoutes from '../../components/account-routes';

const routes = new Set(['login', 'register', 'email-confirmation', 'password-reset', 'profile', 'library']);

export default async function AccountRoutePage({ params, searchParams }: {
  params: Promise<{ segments: string[] }>;
  searchParams: Promise<Record<string, string | string[] | undefined>>;
}) {
  const { segments } = await params;
  const query = await searchParams;
  const route = segments.join('/');
  if (!routes.has(route)) notFound();
  return <AccountRoutes route={route} initialEmail={typeof query.email === 'string' ? query.email : ''}
    initialToken={typeof query.token === 'string' ? query.token : ''} />;
}
