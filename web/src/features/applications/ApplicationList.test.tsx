import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { expect, test } from 'vitest';
import { stubApi } from '../../test/fakeApi';
import ApplicationList from './ApplicationList';

function renderList(routes: Parameters<typeof stubApi>[0]) {
  const calls = stubApi(routes);
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <Routes>
          <Route path="/" element={<ApplicationList />} />
          <Route path="/applications/:id" element={<p>The editor</p>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
  return calls;
}

test('lists applications with their status', async () => {
  renderList({
    'GET /api/v1/applications': () =>
      Response.json([
        {
          id: 1,
          eventName: 'Spring Fair',
          status: 'SUBMITTED',
          eventStart: null,
          updatedAt: '2027-01-01T00:00:00Z',
        },
        {
          id: 2,
          eventName: null,
          status: 'DRAFT',
          eventStart: null,
          updatedAt: '2027-01-02T00:00:00Z',
        },
      ]),
  });

  expect(await screen.findByRole('link', { name: 'Spring Fair' })).toHaveAttribute(
    'href',
    '/applications/1',
  );
  expect(screen.getByText('Submitted')).toBeInTheDocument();
  expect(screen.getByRole('link', { name: 'Untitled application' })).toBeInTheDocument();
});

test('starts a new application and opens it', async () => {
  const calls = renderList({
    'GET /api/v1/applications': () => Response.json([]),
    'POST /api/v1/applications': () => Response.json({ id: 9 }, { status: 201 }),
  });

  fireEvent.click(await screen.findByRole('button', { name: 'New application' }));

  expect(await screen.findByText('The editor')).toBeInTheDocument();
  expect(calls).toContainEqual({ method: 'POST', url: '/api/v1/applications', body: {} });
});
