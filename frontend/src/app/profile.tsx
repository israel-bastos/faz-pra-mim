import { useEffect, useState } from 'react';
import { router } from 'expo-router';
import { ApiFailure, AccountProfile, api } from '../api';
import { accountCopy, AppButton, AppField, AppFrame, AppLink, errorMessage, InlineMessage } from '../components/account-ui';

export default function ProfileScreen() {
  const [profile, setProfile] = useState<AccountProfile | null>(null);
  const [email, setEmail] = useState('');
  const [artisticName, setArtisticName] = useState('');
  const [locality, setLocality] = useState('');
  const [phone, setPhone] = useState('');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    api.currentProfile().then(value => {
      setProfile(value); setEmail(value.email); setArtisticName(value.artisticName); setLocality(value.locality); setPhone(value.phone);
    }).catch(failure => {
      if (failure instanceof ApiFailure && failure.code === 'INVALID_CREDENTIALS') router.replace('/login');
      else setError(errorMessage(failure));
    }).finally(() => setLoading(false));
  }, [attempt]);

  const save = async () => {
    if (!profile) return;
    setSaving(true); setError(''); setNotice('');
    try {
      const updated = await api.updateProfile({ email, artisticName, locality, phone });
      setProfile(updated);
      setNotice(email.trim().toLowerCase() !== profile.email ? accountCopy.pendingEmailChange : accountCopy.saved);
    } catch (failure) { setError(errorMessage(failure)); }
    finally { setSaving(false); }
  };

  return <AppFrame title={accountCopy.profile}>
    {loading ? <InlineMessage>{accountCopy.loading}</InlineMessage> : null}
    {!loading && !error ? <>
      <AppField label={accountCopy.email} value={email} onChangeText={setEmail} keyboardType="email-address" />
      <AppField label={accountCopy.artisticName} value={artisticName} onChangeText={setArtisticName} autoCapitalize="words" />
      <AppField label={accountCopy.locality} value={locality} onChangeText={setLocality} autoCapitalize="words" />
      <AppField label={accountCopy.phone} value={phone} onChangeText={setPhone} keyboardType="phone-pad" />
    </> : null}
    {error ? <InlineMessage error>{error}</InlineMessage> : null}
    {error ? <AppButton label={accountCopy.retry} secondary onPress={() => { setError(''); setLoading(true); setAttempt(value => value + 1); }} /> : null}
    {notice ? <InlineMessage>{notice}</InlineMessage> : null}
    {!loading && !error ? <AppButton label={accountCopy.save} onPress={save} disabled={saving} /> : null}
    <AppLink label={accountCopy.library} onPress={() => router.replace('/library')} />
  </AppFrame>;
}
