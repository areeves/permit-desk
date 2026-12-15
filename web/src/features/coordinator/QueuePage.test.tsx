import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { expect, test } from 'vitest';
import { stubApi } from '../../test/fakeApi';
import QueuePage from './QueuePage';

const item = {
  id: 1,
  eventName: 'Spring Parade',
  venueName: 'Market Street',
  eventStart: '2027-06-01T10:00:00Z',
  expectedAttendance: 800,
};

function renderQueue(items: object[]) {
  stubApi({ 'GET /api/v1/coordinator/applications': () => Response.json(items) });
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
