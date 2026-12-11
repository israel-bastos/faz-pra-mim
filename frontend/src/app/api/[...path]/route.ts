import { proxyApiRequest } from '@/api-proxy';

function proxy(request: Request) {
  return proxyApiRequest(request);
}

export const GET = proxy;
export const POST = proxy;
export const PUT = proxy;
export const PATCH = proxy;
export const DELETE = proxy;
export const HEAD = proxy;
export const OPTIONS = proxy;
