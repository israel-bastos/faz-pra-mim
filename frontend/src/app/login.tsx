import { useState } from 'react';
import { router } from 'expo-router';
import { api } from '../api';
import { accountCopy, AppButton, AppField, AppFrame, AppLink, errorMessage, InlineMessage } from '../components/account-ui';

export default function LoginScreen() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const submit = async () => {
    setLoading(true); setError(''); setNotice('');
    try { await api.login(email, password); router.replace('/library'); }
    catch (failure) { setError(errorMessage(failure)); }
    finally { setLoading(false); }
  };
  const resend = async () => {
    setLoading(true); setError(''); setNotice('');
    try { await api.resendConfirmation(email); setNotice(accountCopy.confirmationResent); }
    catch (failure) { setError(errorMessage(failure)); }
    finally { setLoading(false); }
  };
  return <AppFrame title={accountCopy.login} subtitle={accountCopy.confirmationQuestion}>
    <AppField label={accountCopy.email} value={email} onChangeText={setEmail} keyboardType="email-address" />
    <AppField label={accountCopy.password} value={password} onChangeText={setPassword} secureTextEntry />
    {error ? <InlineMessage error>{error}</InlineMessage> : null}
    {notice ? <InlineMessage>{notice}</InlineMessage> : null}
    <AppButton label={accountCopy.login} onPress={submit} disabled={loading} />
    <AppLink label={accountCopy.forgotPassword} onPress={() => router.push('/password-reset')} />
    <AppLink label={accountCopy.resendConfirmation} onPress={resend} />
    <AppLink label={accountCopy.noAccount} onPress={() => router.push('/register')} />
  </AppFrame>;
}
