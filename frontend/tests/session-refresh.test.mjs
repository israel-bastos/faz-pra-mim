import assert from 'node:assert/strict';
import { afterEach, test } from 'node:test';
import { ApiFailure, api, clearCsrfToken } from '../src/api.ts';

const originalFetch = globalThis.fetch;

afterEach(() => {
  globalThis.fetch = originalFetch;
  clearCsrfToken();
});

test('restores the current account after refreshing an expired access token', async () => {
  const calls = [];
  globalThis.fetch = async (input, init = {}) => {
    const url = String(input);
    calls.push({ url, method: init.method || 'GET' });
    if (url.endsWith('/api/csrf-tokens/current')) return Response.json({ token: 'csrf-token' });
    if (url.endsWith('/api/refresh-tokens')) return new Response(null, { status: 200 });
    if (calls.filter(call => call.url.endsWith('/api/account-profiles/current')).length === 1) {
      return Response.json({ code: 'INVALID_CREDENTIALS' }, { status: 401 });
    }
    return Response.json({ accountId: 'account-1', email: 'artist@example.com' });
  };

  const profile = await api.currentProfile();

  assert.equal(profile.accountId, 'account-1');
  assert.deepEqual(calls.map(call => call.url.split('/api/')[1]), [
    'account-profiles/current', 'csrf-tokens/current', 'refresh-tokens', 'account-profiles/current',
  ]);
});

test('returns the authentication failure when refresh cannot restore the session', async () => {
  globalThis.fetch = async input => {
    const url = String(input);
    if (url.endsWith('/api/csrf-tokens/current')) return Response.json({ token: 'csrf-token' });
    return Response.json({ code: 'INVALID_CREDENTIALS' }, { status: 401 });
  };

  await assert.rejects(api.currentProfile(), failure =>
    failure instanceof ApiFailure && failure.code === 'INVALID_CREDENTIALS');
});
