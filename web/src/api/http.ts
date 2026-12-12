export interface Problem {
  detail?: string;
  /** Field name to message, sent with 422 responses. */
  errors?: Record<string, string>;
}

export class ApiError extends Error {
  readonly status: number;
  readonly problem: Problem | null;

  constructor(status: number, problem: Problem | null) {
    super(problem?.detail ?? `Request failed with status ${status}`);
    this.status = status;
    this.problem = problem;
  }
}

export function readCookie(name: string): string | undefined {
  const pair = document.cookie.split('; ').find((entry) => entry.startsWith(`${name}=`));
  return pair && decodeURIComponent(pair.slice(name.length + 1));
}

export async function csrfToken(): Promise<string> {
  if (!readCookie('XSRF-TOKEN')) {
    // Any response from the API sets the cookie.
    await fetch('/api/v1/config');
  }
  return readCookie('XSRF-TOKEN') ?? '';
}

/** Calls the API with JSON in and out, and throws an ApiError for any failure. */
export async function apiRequest<T>(method: string, url: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = {};
  if (method !== 'GET') {
    headers['X-XSRF-TOKEN'] = await csrfToken();
  }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  const response = await fetch(url, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!response.ok) {
    const isJson = response.headers.get('Content-Type')?.includes('json');
    throw new ApiError(response.status, isJson ? ((await response.json()) as Problem) : null);
  }
  return (await response.json()) as T;
}
