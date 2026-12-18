import { useState } from 'react';
import { router } from 'expo-router';
import { api } from '../api';
import { accountCopy, AppButton, AppField, AppFrame, AppLink, errorMessage, InlineMessage } from '../components/account-ui';

export default function PasswordResetScreen() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [recoveryPhrase, setRecoveryPhrase] = useState('');
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const submit = async () => {
    setLoading(true); setNotice(''); setError('');
    try {
      await api.resetPassword(email, recoveryPhrase, password);
      setPassword(''); setNotice(accountCopy.passwordUpdated);
    } catch (failure) { setError(errorMessage(failure)); }
    finally { setLoading(false); }
  };
  return <AppFrame title={accountCopy.resetTitle}>
    <AppField label={accountCopy.email} value={email} onChangeText={setEmail} keyboardType="email-address" />
    <AppField label={accountCopy.recoveryPhrase} value={recoveryPhrase} onChangeText={setRecoveryPhrase} />
    <InlineMessage>{accountCopy.recoveryPhraseInstructions}</InlineMessage>
    <InlineMessage>{accountCopy.recoveryPhraseLostHelp}</InlineMessage>
    <AppField label={accountCopy.newPassword} value={password} onChangeText={setPassword} secureTextEntry />
    <InlineMessage>{accountCopy.passwordRule}</InlineMessage>
    {error ? <InlineMessage error>{error}</InlineMessage> : null}
    {notice ? <InlineMessage>{notice}</InlineMessage> : null}
    <AppButton label={accountCopy.savePassword} onPress={submit} disabled={loading} />
    <AppLink label={accountCopy.login} onPress={() => router.replace('/login')} />
  </AppFrame>;
}
