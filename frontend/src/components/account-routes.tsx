'use client';

import { FormEvent, useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { AccountProfile, ApiFailure, Song, api } from '../api';
import { ptBR } from '../i18n/pt-BR';

const copy = ptBR.account;
const errors = ptBR.domainErrors;

function failureText(failure: unknown): string {
  if (failure instanceof ApiFailure) return errors[failure.code as keyof typeof errors] || copy.connectionError;
  return copy.connectionError;
}

async function fetchAccountSongs() {
  const first = await api.songs(0, 100);
  const all = [...first.content];
  for (let page = 1; page < first.totalPages; page += 1) all.push(...(await api.songs(page, 100)).content);
  return all;
}

export default function AccountRoutes({ route, initialEmail, initialToken }: { route: string; initialEmail: string; initialToken: string }) {
  const router = useRouter();
  const [email, setEmail] = useState(initialEmail);
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [locality, setLocality] = useState('');
  const [phone, setPhone] = useState('');
  const [token, setToken] = useState(initialToken);
  const [profile, setProfile] = useState<AccountProfile | null>(null);
  const [songs, setSongs] = useState<Song[]>([]);
  const [title, setTitle] = useState('');
  const [artist, setArtist] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const loadSongs = useCallback(async () => {
    try { setSongs(await fetchAccountSongs()); }
    catch (failure) { setError(failureText(failure)); }
  }, []);

  useEffect(() => {
    if (route === 'profile' || route === 'library') {
      api.currentProfile().then(current => setProfile(current)).catch(() => router.replace('/login'));
    }
  }, [route, router]);

  useEffect(() => {
    if (route === 'library') fetchAccountSongs().then(setSongs).catch(failure => setError(failureText(failure)));
  }, [route]);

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

  async function importSongs(event: React.ChangeEvent<HTMLInputElement>) {
    const file = event.currentTarget.files?.[0];
    event.currentTarget.value = '';
    if (!file) return;
    setBusy(true); setError(''); setNotice('');
    try { await api.importSongs(file, file.name); await loadSongs(); setNotice(copy.importComplete); }
    catch (failure) { setError(failureText(failure)); }
    finally { setBusy(false); }
  }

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
    form = <form onSubmit={event => void submit(event, async () => { await api.register({ email, password, artisticName: name, locality, phone }); setNotice(copy.registrationComplete); })}>
      <Field label={copy.email} type="email" value={email} onChange={setEmail} />
      <Field label={copy.password} type="password" value={password} onChange={setPassword} />
      <p>{copy.passwordRule}</p>
      <Field label={copy.artisticName} value={name} onChange={setName} />
      <Field label={copy.locality} value={locality} onChange={setLocality} />
      <Field label={copy.phone} type="tel" value={phone} onChange={setPhone} />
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
    form = token
      ? <form onSubmit={event => void submit(event, async () => { await api.resetPassword(token, password); setNotice(copy.passwordUpdated); })}>
          <Field label={copy.newPassword} type="password" value={password} onChange={setPassword} />
          <button className="guest-primary" disabled={busy}>{copy.savePassword}</button>
        </form>
      : <form onSubmit={event => void submit(event, async () => { await api.requestPasswordReset(email); setNotice(copy.resetSent); })}>
          <Field label={copy.email} type="email" value={email} onChange={setEmail} />
          <button className="guest-primary" disabled={busy}>{copy.sendReset}</button>
        </form>;
  } else if (route === 'profile') {
    heading = copy.profile;
    form = profile ? <form onSubmit={event => void submit(event, async () => {
      const updated = await api.updateProfile({ email, artisticName: name, locality, phone }); setProfile(updated); setNotice(copy.saved);
    })}>
      <Field label={copy.email} type="email" value={email || profile.email} onChange={setEmail} />
      <Field label={copy.artisticName} value={name || profile.artisticName} onChange={setName} />
      <Field label={copy.locality} value={locality || profile.locality} onChange={setLocality} />
      <Field label={copy.phone} type="tel" value={phone || profile.phone} onChange={setPhone} />
      <button className="guest-primary" disabled={busy}>{copy.save}</button>
      <button type="button" onClick={() => void logout()} disabled={busy}>{copy.logout}</button>
    </form> : <p>{copy.loading}</p>;
  } else if (route === 'library') {
    heading = copy.library;
    form = <>
      <p>{profile?.artisticName}</p>
      <form onSubmit={event => void submit(event, async () => {
        await api.addSong({ title, artist, author: null, genre: null, durationSeconds: null, stage: null });
        setTitle(''); setArtist(''); await loadSongs(); setNotice(copy.saved);
      })}>
        <Field label={copy.title} value={title} onChange={setTitle} />
        <Field label={copy.artist} value={artist} onChange={setArtist} />
        <button className="guest-primary" disabled={busy}>{copy.addSong}</button>
      </form>
      <label className="account-field">{copy.importTxt}<input type="file" accept=".txt,text/plain" onChange={event => void importSongs(event)} /></label>
      <ul className="guest-song-list">{songs.map(song => <li key={song.songId}><span><strong>{song.title}</strong><small>{song.artist}</small></span>
        <button type="button" onClick={() => { if (window.confirm(copy.confirmDelete)) void api.deleteSong(song.songId).then(loadSongs).catch(failure => setError(failureText(failure))); }}>{copy.deleteSong}</button>
      </li>)}</ul>
      {songs.length === 0 ? <p>{copy.emptyLibrary}</p> : null}
      <nav className="account-links"><Link href="/profile">{copy.profile}</Link><button type="button" onClick={() => void logout()} disabled={busy}>{copy.logout}</button></nav>
    </>;
  }

  return <main className="guest-shell account-shell"><div className="guest-brand">{copy.brand}</div>
    <section className="guest-card"><h1>{heading}</h1>
      {error ? <p className="guest-error" role="alert">{error}</p> : null}
      {notice ? <p className="guest-notice" role="status">{notice}</p> : null}
      {form}
    </section>
  </main>;
}

function Field({ label, type = 'text', value, onChange }: { label: string; type?: string; value: string; onChange: (value: string) => void }) {
  return <label className="account-field">{label}<input type={type} value={value} onChange={event => onChange(event.target.value)} required /></label>;
}
