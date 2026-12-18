'use client';

import { useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { api } from '../api';
import { ptBR } from '../i18n/pt-BR';

export default function AccountEntryRoute() {
  const router = useRouter();

  useEffect(() => {
    let active = true;
    api.currentProfile().then(() => {
      if (active) router.replace('/library');
    }).catch(() => {
      if (active) router.replace('/login');
    });
    return () => { active = false; };
  }, [router]);

  return <main className="guest-shell account-shell"><section className="guest-card" aria-busy="true">
    <div className="guest-brand">{ptBR.account.brand}</div>
    <p role="status">{ptBR.account.loading}</p>
  </section></main>;
}
