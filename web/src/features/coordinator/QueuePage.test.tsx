import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { expect, test } from 'vitest';
import { stubApi } from '../../test/fakeApi';
import QueuePage from './QueuePage';

const item = {
  id: 1,
  eventName: 'Spring Parade',
  venueName: 'Demoux Promenade',
  eventStart: '2027-06-01T10:00:00Z',
  expectedAttendance: 800,
};

function renderQueue(items: object[], approved: object[] = []) {
  stubApi({
    'GET /api/v1/coordinator/applications': () => Response.json(items),
    'GET /api/v1/coordinator/applications/approved': () => Response.json(approved),
  });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <QueuePage />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

test('marks applications that clash with another, in words', async () => {
  renderQueue([
    { ...item, clashes: 2 },
    { ...item, id: 2, eventName: 'Quiet Picnic', clashes: 0 },
    { ...item, id: 3, eventName: 'Duo', clashes: 1 },
  ]);

  expect(await screen.findByText('Clashes with 2 other applications')).toBeInTheDocument();
  expect(screen.getByText('Clashes with 1 other application')).toBeInTheDocument();
  expect(screen.getAllByText(/Clashes with/)).toHaveLength(2);
});

test('lists approved applications separately, ready for a permit', async () => {
  renderQueue([], [{ ...item, id: 9, eventName: 'Approved Fair' }]);

  expect(
    await screen.findByRole('table', { name: 'Approved applications waiting for a permit' }),
  ).toBeInTheDocument();
  expect(screen.getByRole('link', { name: 'Approved Fair' })).toHaveAttribute(
    'href',
    '/applications/9',
  );
  expect(screen.getByText('Nothing is waiting for routing.')).toBeInTheDocument();
});

test('says when no approved application is waiting', async () => {
  renderQueue([item]);

  expect(await screen.findByText('No approved application is waiting.')).toBeInTheDocument();
});
