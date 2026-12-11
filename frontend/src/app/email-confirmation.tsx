import { useEffect, useState } from 'react';
import { useLocalSearchParams, router } from 'expo-router';
import { api } from '../api';
import { accountCopy, AppButton, AppField, AppFrame, AppLink, errorMessage, InlineMessage } from '../components/account-ui';

export default function EmailConfirmationScreen() {
  const { token } = useLocalSearchParams<{ token?: string }>();
  const [email, setEmail] = useState('');
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(Boolean(token));
  useEffect(() => {
    if (!token || Array.isArray(token)) return;
    api.confirmEmail(token).then(() => {
      setNotice(accountCopy.confirmationSuccess);
      router.replace('/library');
    }).catch(failure => setError(errorMessage(failure))).finally(() => setLoading(false));
  }, [token]);
  const resend = async () => {
    setLoading(true); setError('');
    try { await api.resendConfirmation(email); setNotice(accountCopy.confirmationResent); }
    catch (failure) { setError(errorMessage(failure)); }
    finally { setLoading(false); }
  };
  return <AppFrame title={accountCopy.confirmationTitle}>
    {loading ? <InlineMessage>{accountCopy.confirming}</InlineMessage> : null}
    {!token ? <><AppField label={accountCopy.email} value={email} onChangeText={setEmail} keyboardType="email-address" />
      <AppButton label={accountCopy.resendConfirmation} onPress={resend} disabled={loading} /></> : null}
    {error ? <InlineMessage error>{error}</InlineMessage> : null}
    {notice ? <InlineMessage>{notice}</InlineMessage> : null}
    <AppLink label={accountCopy.login} onPress={() => router.replace('/login')} />
  </AppFrame>;
}
