import { useState } from 'react';
import { router, useLocalSearchParams } from 'expo-router';
import { api } from '../api';
import { accountCopy, AppButton, AppField, AppFrame, AppLink, errorMessage, InlineMessage } from '../components/account-ui';

export default function PasswordResetScreen() {
  const { token } = useLocalSearchParams<{ token?: string }>();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const submit = async () => {
    setLoading(true); setNotice(''); setError('');
    try {
      if (token && !Array.isArray(token)) {
        await api.resetPassword(token, password);
        setPassword(''); setNotice(accountCopy.passwordUpdated);
      } else {
        await api.requestPasswordReset(email);
        setNotice(accountCopy.resetSent);
      }
    } catch (failure) { setError(errorMessage(failure)); }
    finally { setLoading(false); }
  };
  return <AppFrame title={accountCopy.resetTitle}>
    {token ? <><AppField label={accountCopy.newPassword} value={password} onChangeText={setPassword} secureTextEntry />
      <InlineMessage>{accountCopy.passwordRule}</InlineMessage></>
      : <AppField label={accountCopy.email} value={email} onChangeText={setEmail} keyboardType="email-address" />}
    {error ? <InlineMessage error>{error}</InlineMessage> : null}
    {notice ? <InlineMessage>{notice}</InlineMessage> : null}
    <AppButton label={token ? accountCopy.savePassword : accountCopy.sendReset} onPress={submit} disabled={loading} />
    <AppLink label={accountCopy.login} onPress={() => router.replace('/login')} />
  </AppFrame>;
}
