'use client';

import { FormEvent, useEffect, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { AccountProfile, ApiFailure, api } from '../api';
import { ptBR } from '../i18n/pt-BR';
import AccountLibraryPage from './account-library-page';

const copy = ptBR.account;
const errors = ptBR.domainErrors;

function failureText(failure: unknown): string {
  if (failure instanceof ApiFailure) return errors[failure.code as keyof typeof errors] || copy.connectionError;
  return copy.connectionError;
}

export default function AccountRoutes({ route, initialEmail, initialToken }: { route: string; initialEmail: string; initialToken: string }) {
  const router = useRouter();
  const [email, setEmail] = useState(initialEmail);
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [locality, setLocality] = useState('');
  const [phone, setPhone] = useState('');
  const [recoveryPhrase, setRecoveryPhrase] = useState('');
  const [token, setToken] = useState(initialToken);
  const [profile, setProfile] = useState<AccountProfile | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    if (route === 'profile') api.currentProfile().then(current => setProfile(current)).catch(() => router.replace('/login'));
  }, [route, router]);

  async function submit(event: FormEvent<HTMLFormElement>, action: () => Promise<void>) {
    event.preventDefault(); setBusy(true); setError(''); setNotice('');
    try { await action(); }
    catch (failure) { setError(failureText(failure)); }
    finally { setBusy(false); }
  }

  async function logout() {
    setBusy(true); setError('');
    try { await api.logout(); router.push('/login'); }
    catch (failure) { setError(failureText(failure)); }
    finally { setBusy(false); }
  }

  async function resendConfirmation() {
    setBusy(true); setError(''); setNotice('');
    try { await api.resendConfirmation(email); setNotice(copy.confirmationResent); }
    catch (failure) { setError(failureText(failure)); }
    finally { setBusy(false); }
  }

  if (route === 'library') return <AccountLibraryPage />;

  let heading: string = copy.brand;
  let form: React.ReactNode = null;
  if (route === 'login') {
    heading = copy.login;
    form = <form onSubmit={event => void submit(event, async () => { await api.login(email, password); router.push('/library'); })}>
      <Field label={copy.email} type="email" value={email} onChange={setEmail} />
      <Field label={copy.password} type="password" value={password} onChange={setPassword} />
      <button className="guest-primary" disabled={busy}>{copy.login}</button>
      <nav className="account-links"><Link href="/register">{copy.createAccount}</Link><Link href="/password-reset">{copy.forgotPassword}</Link></nav>
    </form>;
  } else if (route === 'register') {
    heading = copy.createAccount;
    form = <form onSubmit={event => void submit(event, async () => {
      await api.register({ email, password, artisticName: name, locality, phone, recoveryPhrase });
      router.push('/library');
    })}>
      <Field label={copy.email} type="email" value={email} onChange={setEmail} />
      <Field label={copy.password} type="password" value={password} onChange={setPassword} />
      <p>{copy.passwordRule}</p>
      <Field label={copy.artisticName} value={name} onChange={setName} />
      <Field label={copy.locality} value={locality} onChange={setLocality} />
      <Field label={copy.phone} type="tel" value={phone} onChange={setPhone} />
      <Field label={copy.recoveryPhrase} value={recoveryPhrase} onChange={setRecoveryPhrase} minLength={30} maxLength={300} />
      <p>{copy.recoveryPhraseInstructions}</p>
      <p>{copy.recoveryPhraseLostHelp}</p>
      <button className="guest-primary" disabled={busy}>{copy.createAccount}</button>
      <Link href="/login">{copy.hasAccount} {copy.login}</Link>
    </form>;
  } else if (route === 'email-confirmation') {
    heading = copy.confirmationTitle;
    form = <form onSubmit={event => void submit(event, async () => { await api.confirmEmail(token); router.push('/library'); })}>
      <Field label={copy.email} type="email" value={email} onChange={setEmail} />
      <Field label={copy.confirmationToken} value={token} onChange={setToken} />
      <button className="guest-primary" disabled={busy}>{copy.confirmationTitle}</button>
      <button type="button" onClick={() => void resendConfirmation()} disabled={busy}>{copy.resendConfirmation}</button>
    </form>;
  } else if (route === 'password-reset') {
    heading = copy.resetTitle;
    form = <form onSubmit={event => void submit(event, async () => {
      await api.resetPassword(email, recoveryPhrase, password);
      setNotice(copy.passwordUpdated);
    })}>
      <Field label={copy.email} type="email" value={email} onChange={setEmail} />
      <Field label={copy.recoveryPhrase} value={recoveryPhrase} onChange={setRecoveryPhrase} minLength={30} maxLength={300} />
      <p>{copy.recoveryPhraseInstructions}</p>
      <Field label={copy.newPassword} type="password" value={password} onChange={setPassword} />
      <p>{copy.passwordRule}</p>
      <button className="guest-primary" disabled={busy}>{copy.savePassword}</button>
      <Link href="/login">{copy.login}</Link>
    </form>;
  } else if (route === 'profile') {
    heading = copy.profile;
    form = profile ? <form onSubmit={event => void submit(event, async () => {
      const updated = await api.updateProfile({ email: email || profile.email, artisticName: name, locality, phone }); setProfile(updated); setNotice(copy.saved);
    })}>
      <Field label={copy.email} type="email" value={email || profile.email} onChange={setEmail} disabled />
      <p>{copy.emailChangeDisabled}</p>
      <Field label={copy.artisticName} value={name || profile.artisticName} onChange={setName} />
      <Field label={copy.locality} value={locality || profile.locality} onChange={setLocality} />
      <Field label={copy.phone} type="tel" value={phone || profile.phone} onChange={setPhone} />
      <button className="guest-primary" disabled={busy}>{copy.save}</button>
      <button type="button" onClick={() => void logout()} disabled={busy}>{copy.logout}</button>
    </form> : <p>{copy.loading}</p>;
  }

  return <main className="guest-shell account-shell"><div className="guest-brand">{copy.brand}</div>
    <section className="guest-card"><h1>{heading}</h1>
      {error ? <p className="guest-error" role="alert">{error}</p> : null}
      {notice ? <p className="guest-notice" role="status">{notice}</p> : null}
      {form}
    </section>
  </main>;
}

function Field({ label, type = 'text', value, onChange, disabled = false, minLength, maxLength }: {
  label: string; type?: string; value: string; onChange: (value: string) => void; disabled?: boolean; minLength?: number; maxLength?: number;
}) {
  return <label className="account-field">{label}<input type={type} value={value} onChange={event => onChange(event.target.value)} required disabled={disabled} minLength={minLength} maxLength={maxLength} /></label>;
}
