export interface CurrentUser {
  email: string;
  displayName: string;
  role: 'APPLICANT' | 'COORDINATOR' | 'REVIEWER' | 'ADMIN';
  department: string | null;
}

/** Resolves to null when nobody is signed in. */
export async function fetchCurrentUser(): Promise<CurrentUser | null> {
  const response = await fetch('/api/v1/auth/me');
  if (response.status === 401) {
    return null;
  }
  if (!response.ok) {
    throw new Error(`User request failed with status ${response.status}`);
  }
  return (await response.json()) as CurrentUser;
}

export class BadCredentialsError extends Error {}

export async function signIn(email: string, password: string): Promise<void> {
  const response = await post(
    '/api/v1/auth/login',
    new URLSearchParams({ username: email, password }),
  );
  if (response.status === 401) {
    throw new BadCredentialsError();
  }
  if (!response.ok) {
    throw new Error(`Sign-in failed with status ${response.status}`);
  }
}

export async function signOut(): Promise<void> {
  const response = await post('/api/v1/auth/logout');
  if (!response.ok) {
    throw new Error(`Sign-out failed with status ${response.status}`);
  }
}

async function post(url: string, body?: URLSearchParams): Promise<Response> {
  return fetch(url, { method: 'POST', body, headers: { 'X-XSRF-TOKEN': await csrfToken() } });
}

async function csrfToken(): Promise<string> {
  if (!readCookie('XSRF-TOKEN')) {
    // Any response from the API sets the cookie.
    await fetch('/api/v1/config');
  }
  return readCookie('XSRF-TOKEN') ?? '';
}

function readCookie(name: string): string | undefined {
  const pair = document.cookie.split('; ').find((entry) => entry.startsWith(`${name}=`));
  return pair && decodeURIComponent(pair.slice(name.length + 1));
}
