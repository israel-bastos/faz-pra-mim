import assert from 'node:assert/strict';
import { test } from 'node:test';
import { proxyApiRequest } from '../src/api-proxy.ts';

test('retries the catalogue once after an upstream timeout', async () => {
  const attempts = [];
  const request = new Request('https://frontend.example/api/genres');
  const response = await proxyApiRequest(request, 'https://backend.example', async (_url, init) => {
    attempts.push(init.signal);
    if (attempts.length === 1) throw new DOMException('Timed out', 'TimeoutError');
    return Response.json([{ name: 'Samba' }]);
  });
  assert.deepEqual(await response.json(), [{ name: 'Samba' }]);
  assert.equal(attempts.length, 2);
  assert.ok(attempts.every(signal => signal instanceof AbortSignal));
});

test('proxies method, body, query, cookies, and CSRF headers without caching', async () => {
  let outgoing;
  const incoming = new Request('https://frontend.example/api/songs?filter=rock', {
    method: 'POST',
    headers: {
      cookie: 'SESSION=opaque; XSRF-TOKEN=token',
      'x-xsrf-token': 'token',
      'content-type': 'application/json',
      authorization: 'Bearer sample',
    },
    body: JSON.stringify({ title: 'Alvorada Voraz' }),
  });

  const response = await proxyApiRequest(incoming, 'https://backend.example', async (url, init) => {
    outgoing = { url: String(url), init };
    return new Response('{"songId":"song-1"}', {
      status: 201,
      headers: { 'content-type': 'application/json', 'set-cookie': 'SESSION=next; Path=/; HttpOnly; SameSite=Lax; Secure' },
    });
  });

  assert.equal(outgoing.url, 'https://backend.example/api/songs?filter=rock');
  assert.equal(outgoing.init.method, 'POST');
  assert.equal(await new Response(outgoing.init.body).text(), JSON.stringify({ title: 'Alvorada Voraz' }));
  assert.equal(outgoing.init.headers.get('cookie'), 'SESSION=opaque; XSRF-TOKEN=token');
  assert.equal(outgoing.init.headers.get('x-xsrf-token'), 'token');
  assert.equal(outgoing.init.headers.get('authorization'), 'Bearer sample');
  assert.equal(outgoing.init.cache, 'no-store');
  assert.equal(response.status, 201);
  assert.equal(response.headers.get('cache-control'), 'no-store');
  assert.deepEqual(response.headers.getSetCookie(), ['SESSION=next; Path=/; HttpOnly; SameSite=Lax; Secure']);
  assert.equal(await response.text(), '{"songId":"song-1"}');
});

test('proxies GET without a body and passes backend errors through', async () => {
  let outgoing;
  const response = await proxyApiRequest(new Request('https://frontend.example/api/songs'), 'http://backend:8080', async (url, init) => {
    outgoing = { url: String(url), init };
    return Response.json({ code: 'UNAUTHORIZED' }, { status: 401 });
  });

  assert.equal(outgoing.init.method, 'GET');
  assert.equal(outgoing.init.body, undefined);
  assert.equal(outgoing.url, 'http://backend:8080/api/songs');
  assert.equal(response.status, 401);
  assert.equal(await response.json().then(body => body.code), 'UNAUTHORIZED');
});

test('proxies write and metadata methods without changing their method or payload', async () => {
  for (const method of ['PUT', 'PATCH', 'DELETE', 'OPTIONS']) {
    let outgoing;
    const hasBody = true;
    const incoming = new Request('https://frontend.example/api/songs/song-1', {
      method,
      body: hasBody ? 'payload' : undefined,
    });
    const response = await proxyApiRequest(incoming, 'http://backend:8080', async (_url, init) => {
      outgoing = init;
      return new Response(null, { status: 204 });
    });

    assert.equal(outgoing.method, method);
    assert.equal(outgoing.body === undefined, !hasBody);
    if (hasBody) assert.equal(await new Response(outgoing.body).text(), 'payload');
    assert.equal(response.status, 204);
  }
});

test('proxies HEAD without returning a response body', async () => {
  let outgoing;
  const response = await proxyApiRequest(new Request('https://frontend.example/api/genres', { method: 'HEAD' }), 'http://backend:8080', async (_url, init) => {
    outgoing = init;
    return new Response(null, { status: 200 });
  });

  assert.equal(outgoing.method, 'HEAD');
  assert.equal(outgoing.body, undefined);
  assert.equal(await response.text(), '');
});
