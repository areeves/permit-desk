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

async function send<T>(
  method: string,
  url: string,
  headers: Record<string, string>,
  body?: BodyInit,
): Promise<T> {
  if (method !== 'GET') {
    headers['X-XSRF-TOKEN'] = await csrfToken();
  }
  const response = await fetch(url, { method, headers, body });
  if (!response.ok) {
    const isJson = response.headers.get('Content-Type')?.includes('json');
    throw new ApiError(response.status, isJson ? ((await response.json()) as Problem) : null);
  }
  return (response.status === 204 ? undefined : await response.json()) as T;
}

/** Calls the API with JSON in and out, and throws an ApiError for any failure. */
export function apiRequest<T>(method: string, url: string, body?: unknown): Promise<T> {
  return send<T>(
    method,
    url,
    body === undefined ? {} : { 'Content-Type': 'application/json' },
    body === undefined ? undefined : JSON.stringify(body),
  );
}

/** Sends a file. The browser adds the multipart content type and boundary itself. */
export function apiUpload<T>(url: string, form: FormData): Promise<T> {
  return send<T>('POST', url, {}, form);
}
