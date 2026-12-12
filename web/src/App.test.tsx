import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen } from '@testing-library/react';
import { expect, test, vi } from 'vitest';
import App from './App';

const applicant = {
  email: 'applicant@example.com',
  displayName: 'Demo Applicant',
  role: 'APPLICANT',
  department: null,
};

/** A tiny stand-in for the API that remembers whether someone is signed in. */
function renderApp({ signedIn = false, password = 'secret', configStatus = 200 } = {}) {
  let session = signedIn;
  const fetchMock = vi.fn(async (url: string, init?: RequestInit) => {
    if (url === '/api/v1/config') {
      return Response.json({ cityName: 'Testville' }, { status: configStatus });
    }
    if (url === '/api/v1/auth/me') {
      return session ? Response.json(applicant) : new Response(null, { status: 401 });
    }
    if (url === '/api/v1/auth/login') {
      session = (init?.body as URLSearchParams).get('password') === password;
      return new Response(null, { status: session ? 204 : 401 });
    }
    session = false;
    return new Response(null, { status: 204 });
  });
  vi.stubGlobal('fetch', fetchMock);
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <App />
    </QueryClientProvider>,
  );
}

async function submitSignIn(password: string) {
  fireEvent.change(await screen.findByLabelText(/email/i), {
    target: { value: applicant.email },
  });
  fireEvent.change(screen.getByLabelText(/password/i), { target: { value: password } });
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }));
}

test('shows the city name from the API', async () => {
  renderApp();

  expect(await screen.findByText(/film shoot in Testville/)).toBeInTheDocument();
  expect(document.title).toBe('Testville Permit Desk');
});

test('says so when the API fails', async () => {
  renderApp({ configStatus: 500 });

  expect(await screen.findByRole('alert')).toHaveTextContent('unavailable');
});

test('signs in and out', async () => {
  renderApp();

  await submitSignIn('secret');
  expect(await screen.findByText(/Demo Applicant \(Applicant\)/)).toBeInTheDocument();

  fireEvent.click(screen.getByRole('button', { name: 'Sign out' }));
  expect(await screen.findByLabelText(/password/i)).toBeInTheDocument();
});

test('explains a wrong password', async () => {
  renderApp();

  await submitSignIn('nope');

  expect(await screen.findByRole('alert')).toHaveTextContent('do not match');
});
