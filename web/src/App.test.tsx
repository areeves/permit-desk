import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { expect, test } from 'vitest';
import App from './App';
import { stubApi } from './test/fakeApi';

const person = (role: string) => ({
  email: 'someone@example.com',
  displayName: 'Demo Person',
  role,
  department: null,
});

function renderApp(routes: Parameters<typeof stubApi>[0]) {
  const calls = stubApi({
    'GET /api/v1/config': () => Response.json({ cityName: 'Testville' }),
    ...routes,
  });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <App />
      </MemoryRouter>
    </QueryClientProvider>,
  );
  return calls;
}

/** The pieces of the API that a person who is signed in out of the box needs. */
function signedInAs(role: string) {
  let session = true;
  return {
    'GET /api/v1/auth/me': () =>
      session ? Response.json(person(role)) : new Response(null, { status: 401 }),
    'POST /api/v1/auth/logout': () => {
      session = false;
      return new Response(null, { status: 204 });
    },
    'GET /api/v1/applications': () => Response.json([]),
  };
}

test('shows the city name from the API', async () => {
  renderApp({ 'GET /api/v1/auth/me': () => new Response(null, { status: 401 }) });

  expect(await screen.findByText(/film shoot in Testville/)).toBeInTheDocument();
  expect(document.title).toBe('Testville Permit Desk');
});

test('says so when the API fails', async () => {
  renderApp({
    'GET /api/v1/config': () => new Response(null, { status: 500 }),
    'GET /api/v1/auth/me': () => new Response(null, { status: 401 }),
  });

  expect(await screen.findByRole('alert')).toHaveTextContent('unavailable');
});

test('signs in, shows the applicant their applications, and signs out', async () => {
  let session = false;
  renderApp({
    'GET /api/v1/auth/me': () =>
      session ? Response.json(person('APPLICANT')) : new Response(null, { status: 401 }),
    'POST /api/v1/auth/login': (body) => {
      session = (body as URLSearchParams).get('password') === 'secret';
      return new Response(null, { status: session ? 204 : 401 });
    },
    'POST /api/v1/auth/logout': () => {
      session = false;
      return new Response(null, { status: 204 });
    },
    'GET /api/v1/applications': () => Response.json([]),
  });

  fireEvent.change(await screen.findByLabelText(/email/i), {
    target: { value: 'someone@example.com' },
  });
  fireEvent.change(screen.getByLabelText(/password/i), { target: { value: 'secret' } });
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }));

  expect(await screen.findByText(/Demo Person \(Applicant\)/)).toBeInTheDocument();
  expect(await screen.findByText(/no applications yet/)).toBeInTheDocument();

  fireEvent.click(screen.getByRole('button', { name: 'Sign out' }));
  expect(await screen.findByLabelText(/password/i)).toBeInTheDocument();
});

test('explains a wrong password', async () => {
  renderApp({
    'GET /api/v1/auth/me': () => new Response(null, { status: 401 }),
    'POST /api/v1/auth/login': () => new Response(null, { status: 401 }),
  });

  fireEvent.change(await screen.findByLabelText(/email/i), { target: { value: 'a@example.com' } });
  fireEvent.change(screen.getByLabelText(/password/i), { target: { value: 'nope' } });
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }));

  expect(await screen.findByRole('alert')).toHaveTextContent('do not match');
});

test('coordinators see the queue of applications waiting for routing', async () => {
  renderApp({
    ...signedInAs('COORDINATOR'),
    'GET /api/v1/coordinator/applications': () => Response.json([]),
  });

  expect(await screen.findByText(/Nothing is waiting/)).toBeInTheDocument();
});

test('reviewers see what is waiting for their department', async () => {
  renderApp({
    ...signedInAs('REVIEWER'),
    'GET /api/v1/reviewer/applications': () => Response.json([]),
  });

  expect(await screen.findByText(/Nothing is waiting for your decision/)).toBeInTheDocument();
});

test('other roles are told there is nothing for them yet', async () => {
  renderApp(signedInAs('ADMIN'));

  expect(await screen.findByText(/no screens for your role/)).toBeInTheDocument();
});
