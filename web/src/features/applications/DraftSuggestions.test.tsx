import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { expect, test } from 'vitest';
import type { Application } from '../../api/applications';
import type { DraftSuggestions, Suggestion } from '../../api/draftSuggestions';
import { problem, stubApi } from '../../test/fakeApi';
import ApplicationEditor from './ApplicationEditor';

const draft: Application = {
  id: 7,
  version: 3,
  revision: 1,
  status: 'DRAFT',
  editable: true,
  withdrawable: true,
  eventName: 'My fair',
  eventType: null,
  venueId: null,
  venueName: null,
  venuePark: false,
  organizerName: null,
  organizerEmail: null,
  organizerPhone: null,
  setupStart: null,
  eventStart: null,
  eventEnd: null,
  teardownEnd: null,
  expectedAttendance: null,
  roadClosure: false,
  alcohol: false,
  foodVendors: false,
  amplifiedSound: false,
  tents: false,
  openFlame: false,
  createdAt: '2027-01-01T00:00:00Z',
  updatedAt: '2027-01-01T00:00:00Z',
};

const empty: Suggestion = {
  eventName: null,
  eventType: null,
  venueId: null,
  unmatchedVenue: null,
  eventDate: null,
  expectedAttendance: null,
  roadClosure: null,
  alcohol: null,
  foodVendors: null,
  amplifiedSound: null,
  tents: null,
  openFlame: null,
};

const ready: DraftSuggestions = {
  status: 'DONE',
  id: 5,
  suggestion: {
    ...empty,
    eventName: { value: 'Harvest Fair', source: 'the Harvest Fair' },
    expectedAttendance: { value: 400, source: null },
    tents: { value: true, source: 'a few tents' },
    eventDate: { value: '2030-06-12', source: 'June 12' },
  },
  unchecked: ['eventName', 'expectedAttendance', 'tents'],
};

const path = '/api/v1/applications/7/draft-suggestions';

function renderEditor(suggestions: DraftSuggestions, routes: Parameters<typeof stubApi>[0] = {}) {
  const calls = stubApi({
    'GET /api/v1/applications/7/attachments': () => Response.json([]),
    [`GET ${path}`]: () => Response.json(suggestions),
    'PUT /api/v1/applications/7': () => Response.json({ ...draft, version: 4 }),
    ...routes,
  });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <ApplicationEditor application={draft} venues={[]} />
    </QueryClientProvider>,
  );
  return calls;
}

test('fills empty fields and marks them as not checked', async () => {
  renderEditor(ready);

  await waitFor(() => expect(screen.getByLabelText('Expected attendance')).toHaveValue(400));
  expect(screen.getByLabelText('Expected attendance')).toHaveAccessibleDescription(
    'Suggested, not checked yet: 400.',
  );
  expect(screen.getByLabelText('Uses tents or canopies')).toBeChecked();
  expect(screen.getByLabelText('Uses tents or canopies')).toHaveAccessibleDescription(
    'Suggested, not checked yet: yes. From your description: a few tents',
  );
  expect(screen.getByRole('status')).toHaveTextContent('Suggestions are ready. 3 fields to check.');
});

test('keeps a value that is already there until the applicant chooses the suggestion', async () => {
  renderEditor(ready);

  const use = await screen.findByRole('button', { name: 'Use this: event name' });
  expect(screen.getByLabelText('Event name')).toHaveValue('My fair');

  fireEvent.click(use);

  expect(screen.getByLabelText('Event name')).toHaveValue('Harvest Fair');
  expect(screen.getByLabelText('Event name')).toHaveFocus();
  expect(screen.queryByRole('button', { name: 'Use this: event name' })).not.toBeInTheDocument();
});

test('keeping your own value leaves it and moves focus to the field', async () => {
  renderEditor(ready);

  fireEvent.click(await screen.findByRole('button', { name: 'Keep mine: event name' }));

  expect(screen.getByLabelText('Event name')).toHaveValue('My fair');
  expect(screen.getByLabelText('Event name')).toHaveFocus();
});

test('editing a suggested value counts as checking it', async () => {
  renderEditor(ready);

  await screen.findByRole('button', { name: 'Looks right: expected attendance' });
  fireEvent.change(screen.getByLabelText('Expected attendance'), { target: { value: '450' } });

  expect(screen.getByRole('status')).toHaveTextContent('2 fields to check');
});

test('a suggested date fills in no times', async () => {
  renderEditor(ready);

  await waitFor(() =>
    expect(screen.getByLabelText('Setup starts')).toHaveAccessibleDescription(
      'Suggested date: June 12, 2030. Enter all four times yourself.',
    ),
  );
  for (const label of ['Setup starts', 'Event starts', 'Event ends', 'Teardown ends']) {
    expect(screen.getByLabelText(label)).toHaveValue('');
  }
});

test('checks are recorded only after the values are saved', async () => {
  const calls = renderEditor(ready, {
    [`POST ${path}/checked`]: () => Response.json({ ...ready, unchecked: ['eventName', 'tents'] }),
  });

  fireEvent.click(await screen.findByRole('button', { name: 'Looks right: expected attendance' }));
  expect(calls.some((call) => call.method !== 'GET')).toBe(false);

  fireEvent.click(screen.getByRole('button', { name: 'Save draft' }));

  await screen.findByText('Draft saved.');
  const writes = calls.filter((call) => call.method !== 'GET');
  expect(writes.map((call) => call.method)).toEqual(['PUT', 'POST']);
  expect(writes[1].body).toEqual({ id: 5, fields: ['expectedAttendance'] });
});

test('nothing is recorded as checked when the save fails', async () => {
  const calls = renderEditor(ready, {
    'PUT /api/v1/applications/7': () => problem(409, { detail: 'Changed elsewhere.' }),
  });

  fireEvent.click(await screen.findByRole('button', { name: 'Looks right: expected attendance' }));
  fireEvent.click(screen.getByRole('button', { name: 'Save draft' }));

  await screen.findByText('Changed elsewhere.');
  expect(calls.some((call) => call.url.endsWith('/checked'))).toBe(false);
});

test('a refused submit takes focus and links to the unchecked field', async () => {
  const message = 'Check the suggested answer for tents or canopies.';
  renderEditor(ready, {
    'POST /api/v1/applications/7/submit': () =>
      problem(422, { errors: { 'suggestions.tents': message } }),
  });

  await screen.findByRole('button', { name: 'Looks right: Uses tents or canopies' });
  fireEvent.click(screen.getByRole('button', { name: 'Submit application' }));

  const link = await screen.findByRole('link', { name: message });
  expect(screen.getByRole('alert')).toHaveFocus();
  fireEvent.click(link);
  expect(screen.getByLabelText('Uses tents or canopies')).toHaveFocus();
});

test('asking for suggestions saves first, then announces that it is working', async () => {
  const none: DraftSuggestions = { status: 'NONE', id: null, suggestion: null, unchecked: [] };
  const calls = renderEditor(none, {
    [`POST ${path}`]: () => Response.json({ ...none, status: 'PENDING', id: 6 }, { status: 202 }),
  });

  fireEvent.change(await screen.findByLabelText('Describe your event (optional)'), {
    target: { value: 'A fair with tents' },
  });
  fireEvent.click(screen.getByRole('button', { name: 'Suggest values' }));

  expect(screen.getByRole('status')).toHaveFocus();
  await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent('Reading your'));
  const writes = calls.filter((call) => call.method !== 'GET');
  expect(writes.map((call) => call.method)).toEqual(['PUT', 'POST']);
  expect(writes[1].body).toMatchObject({ description: 'A fair with tents' });
});

test.each<[DraftSuggestions, string]>([
  [{ status: 'FAILED', id: 6, suggestion: null, unchecked: [] }, 'Suggestions could not be made'],
  [{ status: 'DONE', id: 6, suggestion: empty, unchecked: [] }, 'Nothing was found'],
])('announces %o', async (suggestions, text) => {
  renderEditor(suggestions);

  await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent(text));
});
