import { useEffect, useState } from 'react';
import { ActivityIndicator, Text, View } from 'react-native';
import { router } from 'expo-router';
import { api } from '../api';
import { accountCopy, AppButton, AppFrame, errorMessage } from '../components/account-ui';

export default function IndexRoute() {
  const [error, setError] = useState('');
  const [attempt, setAttempt] = useState(0);
  useEffect(() => {
    let active = true;
    api.currentProfile().then(() => {
      if (active) router.replace('/library');
    }).catch((failure: unknown) => {
      if (!active) return;
      if (failure instanceof Error && 'code' in failure && (failure as { code: string }).code === 'INVALID_CREDENTIALS') router.replace('/login');
      else setError(errorMessage(failure));
    });
    return () => { active = false; };
  }, [attempt]);
  return <AppFrame>
    {error ? <><Text style={{ color: '#A33A36', marginBottom: 16 }}>{error}</Text><AppButton label={accountCopy.retry} onPress={() => { setError(''); setAttempt(value => value + 1); }} /></>
      : <View style={{ alignItems: 'center', padding: 40 }}><ActivityIndicator color="#23745B" /><Text style={{ color: '#59645F', marginTop: 12 }}>{accountCopy.loading}</Text></View>}
  </AppFrame>;
}
