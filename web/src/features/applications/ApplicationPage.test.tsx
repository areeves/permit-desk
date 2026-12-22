import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { expect, test } from 'vitest';
import type { Application } from '../../api/applications';
import { problem, stubApi } from '../../test/fakeApi';
import ApplicationPage from './ApplicationPage';

const draft: Application = {
  id: 7,
  version: 3,
  revision: 1,
  status: 'DRAFT',
  editable: true,
  withdrawable: true,
  eventName: 'Spring Fair',
  eventType: 'STREET_FAIR',
  venueId: 1,
  venueName: 'Lestib Square',
  venuePark: false,
  organizerName: null,
  organizerEmail: null,
  organizerPhone: null,
  setupStart: null,
  eventStart: null,
  eventEnd: null,
  teardownEnd: null,
  expectedAttendance: 200,
  roadClosure: false,
  alcohol: false,
  foodVendors: true,
  amplifiedSound: false,
  tents: false,
  openFlame: false,
  createdAt: '2027-01-01T00:00:00Z',
  updatedAt: '2027-01-01T00:00:00Z',
};

const history = [
  {
    at: '2027-01-01T00:00:00Z',
    actorType: 'PERSON',
    actorName: 'Demo Applicant',
    action: 'CREATED',
    fromStatus: null,
    toStatus: 'DRAFT',
    comment: null,
  },
];

function renderPage(routes: Parameters<typeof stubApi>[0]) {
  const calls = stubApi({
    'GET /api/v1/venues': () => Response.json([{ id: 1, name: 'Lestib Square', park: false }]),
    'GET /api/v1/applications/7/history': () => Response.json(history),
    'GET /api/v1/applications/7/attachments': () => Response.json([]),
    'GET /api/v1/applications/7/draft-suggestions': () =>
      Response.json({ status: 'NONE', id: null, suggestion: null, unchecked: [] }),
    ...routes,
  });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={['/applications/7']}>
        <Routes>
          <Route path="/applications/:id" element={<ApplicationPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
  return calls;
}

test('shows the saved details and the history', async () => {
  renderPage({ 'GET /api/v1/applications/7': () => Response.json(draft) });

  expect(await screen.findByLabelText('Event name')).toHaveValue('Spring Fair');
  expect(screen.getByLabelText('Venue')).toHaveValue('1');
  expect(screen.getByLabelText('Has food vendors')).toBeChecked();
  expect(await screen.findByText(/Started by Demo Applicant/)).toBeInTheDocument();
});

test('saves a draft with the version that was read', async () => {
  const calls = renderPage({
    'GET /api/v1/applications/7': () => Response.json(draft),
    'PUT /api/v1/applications/7': () => Response.json({ ...draft, version: 4 }),
  });

  fireEvent.change(await screen.findByLabelText('Event name'), {
    target: { value: 'Summer Fair' },
  });
  fireEvent.click(screen.getByRole('button', { name: 'Save draft' }));

  expect(await screen.findByText('Draft saved.')).toBeInTheDocument();
  const save = calls.find((call) => call.method === 'PUT');
  expect(save?.body).toMatchObject({
    eventName: 'Summer Fair',
    venueId: 1,
    expectedAttendance: 200,
    foodVendors: true,
    version: 3,
  });
});

test('shows what is missing when a submit is refused, and keeps the typed text', async () => {
  renderPage({
    'GET /api/v1/applications/7': () => Response.json(draft),
    'PUT /api/v1/applications/7': () => Response.json({ ...draft, version: 4 }),
    'POST /api/v1/applications/7/submit': () =>
      problem(422, {
        detail: 'Incomplete.',
        errors: { organizerName: 'Enter the organizer name.' },
      }),
  });

  fireEvent.change(await screen.findByLabelText('Event name'), { target: { value: 'Kept' } });
  fireEvent.click(screen.getByRole('button', { name: 'Submit application' }));

  const link = await screen.findByRole('link', { name: 'Enter the organizer name.' });
  expect(screen.getByRole('alert')).toHaveFocus();
  fireEvent.click(link);
  expect(screen.getByLabelText('Organizer name')).toHaveFocus();
  expect(screen.getByLabelText('Organizer name')).toHaveAccessibleDescription(
    'Enter the organizer name.',
  );
  expect(screen.getByLabelText('Event name')).toHaveValue('Kept');
});

test('a submitted application is read-only and can be withdrawn after confirming', async () => {
  const submitted = { ...draft, status: 'SUBMITTED' as const, editable: false };
  const calls = renderPage({
    'GET /api/v1/applications/7': () => Response.json(submitted),
    'POST /api/v1/applications/7/withdraw': () =>
      Response.json({ ...submitted, status: 'WITHDRAWN', withdrawable: false }),
  });

  expect(await screen.findByLabelText('Event name')).toBeDisabled();
  expect(screen.queryByRole('button', { name: 'Save draft' })).not.toBeInTheDocument();

  fireEvent.click(screen.getByRole('button', { name: 'Withdraw application' }));
  fireEvent.click(await screen.findByRole('button', { name: 'Withdraw' }));

  expect(await screen.findByText('Application withdrawn.')).toBeInTheDocument();
  expect(calls.some((call) => call.url.endsWith('/withdraw'))).toBe(true);
  expect(screen.queryByRole('button', { name: 'Withdraw application' })).not.toBeInTheDocument();
});

test('says so when the application does not exist', async () => {
  renderPage({
    'GET /api/v1/applications/7': () => problem(404, { detail: 'No such application.' }),
  });

  expect(await screen.findByText('There is no such application.')).toBeInTheDocument();
});

test('names a missing document and leads to its upload button', async () => {
  const message = 'Upload the certificate of insurance.';
  renderPage({
    'GET /api/v1/applications/7': () => Response.json(draft),
    'GET /api/v1/applications/7/attachments': () =>
      Response.json([
        {
          kind: 'INSURANCE_CERTIFICATE',
          label: 'Certificate of insurance',
          required: true,
          reason: 'Every event needs one.',
          attachment: null,
        },
      ]),
    'PUT /api/v1/applications/7': () => Response.json({ ...draft, version: 4 }),
    'POST /api/v1/applications/7/submit': () =>
      problem(422, { errors: { 'attachments.INSURANCE_CERTIFICATE': message } }),
  });

  await screen.findByLabelText('Upload certificate of insurance');
  fireEvent.click(screen.getByRole('button', { name: 'Submit application' }));
  fireEvent.click(await screen.findByRole('link', { name: message }));

  const upload = screen.getByLabelText('Upload certificate of insurance');
  expect(upload).toHaveFocus();
  expect(upload).toHaveAttribute('aria-invalid', 'true');
  expect(upload).toHaveAccessibleDescription(message);
});

test('shows the change request and offers to resubmit', async () => {
  const returned = { ...draft, status: 'CHANGES_REQUESTED' as const };
  renderPage({
    'GET /api/v1/applications/7': () => Response.json(returned),
    'GET /api/v1/applications/7/history': () =>
      Response.json([
        {
          at: '2027-01-02T00:00:00Z',
          actorType: 'PERSON',
          actorName: 'Police Reviewer',
          action: 'CHANGES_REQUESTED',
          fromStatus: 'IN_REVIEW',
          toStatus: 'CHANGES_REQUESTED',
          comment: 'Widen the fire lane.',
        },
      ]),
  });

  expect(await screen.findByRole('alert')).toHaveTextContent('Widen the fire lane.');
  expect(screen.getByRole('button', { name: 'Resubmit application' })).toBeInTheDocument();
});
