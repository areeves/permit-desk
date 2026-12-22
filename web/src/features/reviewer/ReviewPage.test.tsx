import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { expect, test } from 'vitest';
import type { Application } from '../../api/applications';
import type { ReviewDetail } from '../../api/reviewer';
import { problem, stubApi } from '../../test/fakeApi';
import ReviewPage from './ReviewPage';

const application: Application = {
  id: 7,
  version: 4,
  revision: 2,
  status: 'IN_REVIEW',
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

const waiting: ReviewDetail = {
  application,
  review: { code: 'POLICE', name: 'Police', status: 'PENDING', comment: null },
  documents: [
    {
      kind: 'ROUTE_MAP',
      label: 'Route map',
      required: true,
      reason: 'The event closes a road.',
      attachment: {
        id: 3,
        filename: 'route.pdf',
        contentType: 'application/pdf',
        sizeBytes: 10,
        uploadedAt: '2027-01-01T00:00:00Z',
      },
    },
  ],
  history: [],
};

const asked: ReviewDetail = {
  ...waiting,
  application: { ...application, status: 'CHANGES_REQUESTED' },
  review: { ...waiting.review, status: 'CHANGES_REQUESTED', comment: 'Widen the fire lane.' },
};

function renderPage(routes: Parameters<typeof stubApi>[0]) {
  const calls = stubApi({
    'GET /api/v1/reviewer/applications/7': () => Response.json(waiting),
    'GET /api/v1/reviewer/applications': () => Response.json([]),
    ...routes,
  });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={['/applications/7']}>
        <Routes>
          <Route path="/applications/:id" element={<ReviewPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
  return calls;
}

const posted = (calls: ReturnType<typeof stubApi>) =>
  calls.filter((call) => call.method === 'POST');

test('links to the documents', async () => {
  renderPage({});

  expect(await screen.findByRole('link', { name: 'route.pdf' })).toHaveAttribute(
    'href',
    '/api/v1/reviewer/applications/7/attachments/3/content',
  );
});

test('will not request changes without a comment', async () => {
  const calls = renderPage({});

  fireEvent.click(await screen.findByRole('button', { name: 'Request changes' }));

  expect(screen.getByLabelText('Comment')).toHaveAttribute('aria-invalid', 'true');
  expect(screen.getByLabelText('Comment')).toHaveFocus();
  expect(posted(calls)).toHaveLength(0);
});

test('requests changes with the comment and the revision that was read', async () => {
  const calls = renderPage({
    'POST /api/v1/reviewer/applications/7/decision': () => Response.json(asked),
  });

  fireEvent.change(await screen.findByLabelText('Comment'), {
    target: { value: 'Widen the fire lane.' },
  });
  fireEvent.click(screen.getByRole('button', { name: 'Request changes' }));

  expect(await screen.findByText(/Police: Changes requested/)).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Approve' })).not.toBeInTheDocument();
  expect(posted(calls)[0]?.body).toEqual({
    decision: 'REQUEST_CHANGES',
    comment: 'Widen the fire lane.',
    revision: 2,
  });
});

test('asks before rejecting', async () => {
  const calls = renderPage({
    'POST /api/v1/reviewer/applications/7/decision': () => Response.json(asked),
  });

  fireEvent.change(await screen.findByLabelText('Comment'), { target: { value: 'No.' } });
  fireEvent.click(screen.getByRole('button', { name: 'Reject' }));
  expect(posted(calls)).toHaveLength(0);

  fireEvent.click(await screen.findByRole('button', { name: 'Reject application' }));
  expect(await screen.findByText(/Police: Changes requested/)).toBeInTheDocument();
  expect(posted(calls)[0]?.body).toMatchObject({ decision: 'REJECT' });
});

test('says why a decision was refused', async () => {
  renderPage({
    'POST /api/v1/reviewer/applications/7/decision': () =>
      problem(409, { detail: 'Your department has already decided.' }),
  });

  fireEvent.click(await screen.findByRole('button', { name: 'Approve' }));

  expect(await screen.findByText('Your department has already decided.')).toBeInTheDocument();
});
