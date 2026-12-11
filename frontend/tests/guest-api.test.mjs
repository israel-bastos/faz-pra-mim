import assert from 'node:assert/strict';
import { afterEach, test } from 'node:test';
import { api, clearCsrfToken } from '../src/api.ts';

const originalFetch = globalThis.fetch;

afterEach(() => {
  globalThis.fetch = originalFetch;
  clearCsrfToken();
});

test('public MusicBrainz search uses the same-origin API without trying account refresh', async () => {
  const calls = [];
  globalThis.fetch = async (input, init = {}) => {
    calls.push({ url: String(input), init });
    return Response.json([]);
  };

  await api.searchPublicMusicBrainz('O Sol', 'Vitor Kley');

  assert.match(calls[0].url, /\/api\/musicbrainz-recordings\?title=O%20Sol&artist=Vitor%20Kley$/);
  assert.equal(calls[0].init.credentials, 'include');
  assert.equal(calls.some(call => call.url.endsWith('/api/refresh-tokens')), false);
});

test('public suggestion sends session songs through the same-origin API with CSRF and no account refresh', async () => {
  const calls = [];
  globalThis.fetch = async (input, init = {}) => {
    const url = String(input);
    calls.push({ url, init });
    if (url.endsWith('/api/csrf-tokens/current')) return Response.json({ token: 'csrf-token' });
    return Response.json({ songs: [] });
  };

  await api.generateGuestSuggestion({
    durationMinutes: 60, setCount: 1, genre: null, notes: null, intention: null,
    songs: [{ songId: 'song-1', title: 'Title', artist: 'Artist', durationSeconds: 900 }],
  });

  const submit = calls.find(call => call.url.endsWith('/api/repertoire-suggestions'));
  assert.ok(submit);
  assert.equal(submit.init.credentials, 'include');
  assert.equal(new Headers(submit.init.headers).get('X-XSRF-TOKEN'), 'csrf-token');
  assert.deepEqual(JSON.parse(submit.init.body), {
    durationMinutes: 60, setCount: 1, genre: null, notes: null, intention: null,
    songs: [{ songId: 'song-1', title: 'Title', artist: 'Artist', durationSeconds: 900 }],
  });
  assert.equal(calls.some(call => call.url.endsWith('/api/refresh-tokens')), false);
});
