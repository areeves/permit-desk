import { vi } from 'vitest';

type Handler = (body: unknown) => Response | Promise<Response>;

export interface Call {
  method: string;
  url: string;
  body: unknown;
}

/**
 * Replaces fetch with routes keyed like "GET /api/v1/config". Any request without a route
 * fails the test. Returns the requests that were made.
 */
export function stubApi(routes: Record<string, Handler>): Call[] {
  document.cookie = 'XSRF-TOKEN=test-token';
  const calls: Call[] = [];
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string, init?: RequestInit) => {
      const method = init?.method ?? 'GET';
      const body = init?.body instanceof URLSearchParams ? init.body : parse(init?.body);
      calls.push({ method, url, body });
      const handler = routes[`${method} ${url}`];
      if (!handler) {
        throw new Error(`Unexpected request: ${method} ${url}`);
      }
      return handler(body);
    }),
  );
  return calls;
}

function parse(body: BodyInit | null | undefined): unknown {
  if (body instanceof FormData) {
    return body;
  }
  return typeof body === 'string' ? JSON.parse(body) : undefined;
}

export const problem = (status: number, body: object) =>
  Response.json(body, { status, headers: { 'Content-Type': 'application/problem+json' } });
