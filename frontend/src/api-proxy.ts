const REQUEST_HEADERS = ['accept', 'authorization', 'content-type', 'cookie', 'x-xsrf-token'];
const RESPONSE_HEADERS = [
  'cache-control',
  'content-disposition',
  'content-type',
  'location',
  'retry-after',
  'vary',
  'www-authenticate',
];

export async function proxyApiRequest(
  request: Request,
  backendBaseUrl = process.env.BACKEND_URL || 'http://localhost:8080',
  fetcher: typeof fetch = fetch,
): Promise<Response> {
  const incomingUrl = new URL(request.url);
  const targetUrl = new URL(`${incomingUrl.pathname}${incomingUrl.search}`, backendBaseUrl);
  const headers = new Headers();

  for (const name of REQUEST_HEADERS) {
    const value = request.headers.get(name);
    if (value !== null) headers.set(name, value);
  }

  const hasBody = request.method !== 'GET' && request.method !== 'HEAD';
  const options: RequestInit = {
    method: request.method,
    headers,
    body: hasBody ? await request.arrayBuffer() : undefined,
    cache: 'no-store',
    redirect: 'manual',
  };
  let backendResponse: Response;
  if (request.method === 'GET' && incomingUrl.pathname === '/api/genres') {
    try {
      backendResponse = await fetcher(targetUrl, { ...options, signal: AbortSignal.timeout(20_000) });
    } catch (error) {
      if (!(error instanceof DOMException) || error.name !== 'TimeoutError') throw error;
      backendResponse = await fetcher(targetUrl, { ...options, signal: AbortSignal.timeout(65_000) });
    }
  } else {
    backendResponse = await fetcher(targetUrl, options);
  }

  const responseHeaders = new Headers();
  for (const name of RESPONSE_HEADERS) {
    const value = backendResponse.headers.get(name);
    if (value !== null) responseHeaders.set(name, value);
  }
  for (const cookie of backendResponse.headers.getSetCookie()) {
    responseHeaders.append('set-cookie', cookie);
  }
  responseHeaders.set('cache-control', 'no-store');

  const body = request.method === 'HEAD' || backendResponse.status === 204 || backendResponse.status === 304
    ? null
    : backendResponse.body;
  return new Response(body, {
    status: backendResponse.status,
    statusText: backendResponse.statusText,
    headers: responseHeaders,
  });
}
