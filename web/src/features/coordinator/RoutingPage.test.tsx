import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { expect, test } from 'vitest';
import type { Application } from '../../api/applications';
import type { RoutingDetail } from '../../api/coordinator';
import { stubApi } from '../../test/fakeApi';
import RoutingPage from './RoutingPage';

const application: Application = {
  id: 7,
  version: 1,
  revision: 1,
  status: 'SUBMITTED',
  editable: false,
  withdrawable: true,
  eventName: 'Spring Parade',
  eventType: 'PARADE',
  venueId: 1,
  venueName: 'Market Street',
  venuePark: false,
  organizerName: 'Pat',
  organizerEmail: 'pat@example.com',
  organizerPhone: null,
  setupStart: null,
  eventStart: '2027-06-01T10:00:00Z',
  eventEnd: '2027-06-01T14:00:00Z',
  teardownEnd: null,
  expectedAttendance: 800,
  roadClosure: true,
  alcohol: false,
  foodVendors: false,
  amplifiedSound: false,
  tents: false,
  openFlame: false,
  createdAt: '2027-01-01T00:00:00Z',
  updatedAt: '2027-01-01T00:00:00Z',
};

const departments = [
  { code: 'FIRE', name: 'Fire Department' },
  { code: 'POLICE', name: 'Police Department' },
  { code: 'TRANSPORTATION', name: 'Transportation' },
];

const waiting: RoutingDetail = {
  application,
  suggestions: [
    { code: 'POLICE', name: 'Police Department', reasons: ['Closes a road'] },
    { code: 'TRANSPORTATION', name: 'Transportation', reasons: ['Closes a road'] },
  ],
  departments,
  reviews: [],
  clashes: [],
};

function renderPage(routes: Parameters<typeof stubApi>[0]) {
  const calls = stubApi(routes);
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={['/applications/7']}>
        <Routes>
          <Route path="/applications/:id" element={<RoutingPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
  return calls;
}

test('pre-selects the suggested departments and explains why', async () => {
  renderPage({ 'GET /api/v1/coordinator/applications/7': () => Response.json(waiting) });

  expect(await screen.findByLabelText(/Police Department.*Closes a road/)).toBeChecked();
  expect(screen.getByLabelText(/Transportation/)).toBeChecked();
  expect(screen.getByLabelText('Fire Department')).not.toBeChecked();
});

test('sends the chosen departments to review', async () => {
  const sent: RoutingDetail = {
    ...waiting,
    application: { ...application, status: 'IN_REVIEW' },
    reviews: [
      { code: 'FIRE', name: 'Fire Department', status: 'PENDING', comment: null },
      { code: 'POLICE', name: 'Police Department', status: 'PENDING', comment: null },
    ],
  };
  const calls = renderPage({
    'GET /api/v1/coordinator/applications/7': () => Response.json(waiting),
    'PUT /api/v1/coordinator/applications/7/routing': () => Response.json(sent),
    'GET /api/v1/coordinator/applications': () => Response.json([]),
  });

  fireEvent.click(await screen.findByLabelText('Fire Department'));
  fireEvent.click(screen.getByLabelText(/Transportation/));
  fireEvent.click(screen.getByRole('button', { name: 'Send to review' }));

  expect(await screen.findByText('Department reviews')).toBeInTheDocument();
  expect(calls.find((call) => call.method === 'PUT')?.body).toEqual({
    departments: ['POLICE', 'FIRE'],
  });
});

test('needs at least one department, and says when no rule applied', async () => {
  renderPage({
    'GET /api/v1/coordinator/applications/7': () => Response.json({ ...waiting, suggestions: [] }),
  });

  expect(await screen.findByText(/No routing rule applies/)).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Send to review' })).toBeDisabled();
});

test('lists applications that clash with this one, and still allows sending it', async () => {
  renderPage({
    'GET /api/v1/coordinator/applications/7': () =>
      Response.json({
        ...waiting,
        clashes: [
          {
            id: 3,
            eventName: 'Farmers Market',
            status: 'IN_REVIEW',
            setupStart: '2027-06-01T08:00:00Z',
            teardownEnd: '2027-06-01T18:00:00Z',
          },
        ],
      }),
  });

  expect(await screen.findByText(/1 other application uses this venue/)).toBeInTheDocument();
  expect(screen.getByRole('link', { name: 'Farmers Market' })).toHaveAttribute(
    'href',
    '/applications/3',
  );
  expect(screen.getByText(/In review/)).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Send to review' })).toBeEnabled();
});

test('says when nothing clashes', async () => {
  renderPage({ 'GET /api/v1/coordinator/applications/7': () => Response.json(waiting) });

  expect(await screen.findByText(/No other application uses this venue/)).toBeInTheDocument();
});
