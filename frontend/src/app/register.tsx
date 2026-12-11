import { useState } from 'react';
import { router } from 'expo-router';
import { api } from '../api';
import { accountCopy, AppButton, AppField, AppFrame, AppLink, errorMessage, InlineMessage } from '../components/account-ui';

export default function RegisterScreen() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [artisticName, setArtisticName] = useState('');
  const [locality, setLocality] = useState('');
  const [phone, setPhone] = useState('');
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const submit = async () => {
    setLoading(true); setError(''); setNotice('');
    try {
      await api.register({ email, password, artisticName, locality, phone });
      setPassword(''); setNotice(accountCopy.registrationComplete);
    } catch (failure) { setError(errorMessage(failure)); }
    finally { setLoading(false); }
  };
  return <AppFrame title={accountCopy.createAccount}>
    <AppField label={accountCopy.email} value={email} onChangeText={setEmail} keyboardType="email-address" />
    <AppField label={accountCopy.password} value={password} onChangeText={setPassword} secureTextEntry />
    <InlineMessage>{accountCopy.passwordRule}</InlineMessage>
    <AppField label={accountCopy.artisticName} value={artisticName} onChangeText={setArtisticName} autoCapitalize="words" />
    <AppField label={accountCopy.locality} value={locality} onChangeText={setLocality} autoCapitalize="words" />
    <AppField label={accountCopy.phone} value={phone} onChangeText={setPhone} keyboardType="phone-pad" />
    {error ? <InlineMessage error>{error}</InlineMessage> : null}
    {notice ? <InlineMessage>{notice}</InlineMessage> : null}
    <AppButton label={accountCopy.createAccount} onPress={submit} disabled={loading} />
    <AppLink label={accountCopy.hasAccount} onPress={() => router.replace('/login')} />
  </AppFrame>;
}
