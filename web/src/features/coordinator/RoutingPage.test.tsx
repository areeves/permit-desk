import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { expect, test } from 'vitest';
import type { Application } from '../../api/applications';
import type { RoutingDetail } from '../../api/coordinator';
import { problem, stubApi } from '../../test/fakeApi';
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
  venueName: 'Demoux Promenade',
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
  const calls = stubApi({
    'GET /api/v1/coordinator/applications/7/history': () => Response.json([]),
    'GET /api/v1/coordinator/applications/7/certificate-check': () =>
      Response.json({ status: 'NONE', details: null, flags: [] }),
    ...routes,
  });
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

const approved: RoutingDetail = {
  ...waiting,
  application: { ...application, status: 'APPROVED' },
  reviews: [{ code: 'POLICE', name: 'Police Department', status: 'APPROVED', comment: null }],
};

const issuedClash = {
  id: 3,
  eventName: 'Farmers Market',
  status: 'ISSUED' as const,
  setupStart: '2027-06-01T08:00:00Z',
  teardownEnd: '2027-06-01T18:00:00Z',
};

test('issues the permit of an approved application and moves focus to the result', async () => {
  const issued: RoutingDetail = {
    ...approved,
    application: { ...application, status: 'ISSUED', version: 2 },
  };
  const calls = renderPage({
    'GET /api/v1/coordinator/applications/7': () => Response.json(approved),
    'POST /api/v1/coordinator/applications/7/permit': () => Response.json(issued),
    'GET /api/v1/coordinator/applications/approved': () => Response.json([]),
    'GET /api/v1/coordinator/applications/7/history': () => Response.json([]),
  });

  fireEvent.click(await screen.findByRole('button', { name: 'Issue permit' }));

  expect(await screen.findByText('The permit has been issued.')).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Issue permit' })).not.toBeInTheDocument();
  expect(screen.getByRole('heading', { name: 'Permit' })).toHaveFocus();
  expect(calls.some((call) => call.method === 'POST')).toBe(true);
});

test('cannot issue while a permit is already issued for the same venue and time', async () => {
  renderPage({
    'GET /api/v1/coordinator/applications/7': () =>
      Response.json({ ...approved, clashes: [issuedClash] }),
  });

  expect(await screen.findByText(/so this one cannot be issued/)).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Issue permit' })).toBeDisabled();
});

test('a clash with an application that is only approved still allows issuing', async () => {
  renderPage({
    'GET /api/v1/coordinator/applications/7': () =>
      Response.json({ ...approved, clashes: [{ ...issuedClash, status: 'APPROVED' }] }),
  });

  expect(await screen.findByRole('button', { name: 'Issue permit' })).toBeEnabled();
  expect(screen.getByText(/Only a permit that is already issued/)).toBeInTheDocument();
});

test('shows the server reason when issuing is refused', async () => {
  renderPage({
    'GET /api/v1/coordinator/applications/7': () => Response.json(approved),
    'POST /api/v1/coordinator/applications/7/permit': () =>
      problem(409, { detail: 'A permit is already issued for this venue at an overlapping time.' }),
  });

  fireEvent.click(await screen.findByRole('button', { name: 'Issue permit' }));

  expect(await screen.findByText(/A permit is already issued for this venue/)).toBeInTheDocument();
});

test('shows the history of the application', async () => {
  renderPage({
    'GET /api/v1/coordinator/applications/7': () => Response.json(approved),
    'GET /api/v1/coordinator/applications/7/history': () =>
      Response.json([
        {
          at: '2027-01-02T10:00:00Z',
          actorType: 'PERSON',
          actorName: 'Demo Coordinator',
          action: 'ROUTED',
          fromStatus: 'SUBMITTED',
          toStatus: 'IN_REVIEW',
          comment: null,
        },
      ]),
  });

  expect(await screen.findByText('Sent to review by Demo Coordinator')).toBeInTheDocument();
  expect(screen.getByRole('heading', { name: 'History' })).toBeInTheDocument();
});
