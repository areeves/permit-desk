import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen } from '@testing-library/react';
import { expect, test } from 'vitest';
import type { Application, Requirement } from '../../api/applications';
import { problem, stubApi } from '../../test/fakeApi';
import AttachmentsPanel from './AttachmentsPanel';

const application = { id: 7, editable: true } as Application;

const missing: Requirement[] = [
  {
    kind: 'INSURANCE_CERTIFICATE',
    label: 'Certificate of insurance',
    required: true,
    reason: 'Every event needs one.',
    attachment: null,
  },
  {
    kind: 'SITE_PLAN',
    label: 'Site plan',
    required: true,
    reason: 'Needed because the event has tents.',
    attachment: {
      id: 3,
      filename: 'plan.pdf',
      contentType: 'application/pdf',
      sizeBytes: 2048,
      uploadedAt: '2027-01-01T00:00:00Z',
    },
  },
  { kind: 'ROUTE_MAP', label: 'Route map', required: false, reason: null, attachment: null },
];

function renderPanel(
  routes: Parameters<typeof stubApi>[0],
  props: { application?: Application; errors?: Record<string, string> } = {},
) {
  const calls = stubApi({
    'GET /api/v1/applications/7/attachments': () => Response.json(missing),
    ...routes,
  });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <AttachmentsPanel
        application={props.application ?? application}
        errors={props.errors ?? {}}
      />
    </QueryClientProvider>,
  );
  return calls;
}

test('shows what is needed, what is missing and what is uploaded', async () => {
  renderPanel({});

  expect(await screen.findByText('Every event needs one.')).toBeInTheDocument();
  expect(screen.getByText('Missing')).toBeInTheDocument();
  expect(screen.getByText('Uploaded')).toBeInTheDocument();
  expect(screen.getByText('Not needed')).toBeInTheDocument();
  expect(screen.getByRole('link', { name: 'plan.pdf' })).toHaveAttribute(
    'href',
    '/api/v1/applications/7/attachments/3/content',
  );
  expect(screen.getByText(/2 KB/)).toBeInTheDocument();
});

test('uploads the chosen file with its kind', async () => {
  const calls = renderPanel({
    'POST /api/v1/applications/7/attachments': () => Response.json({ id: 9 }, { status: 201 }),
  });

  const file = new File(['%PDF-1.4'], 'cert.pdf', { type: 'application/pdf' });
  fireEvent.change(await screen.findByLabelText('Upload certificate of insurance'), {
    target: { files: [file] },
  });

  await screen.findByText('Every event needs one.');
  const post = calls.find((call) => call.method === 'POST');
  const form = post?.body as FormData;
  expect(form.get('kind')).toBe('INSURANCE_CERTIFICATE');
  expect((form.get('file') as File).name).toBe('cert.pdf');
});

test('explains why a file was refused', async () => {
  renderPanel({
    'POST /api/v1/applications/7/attachments': () =>
      problem(415, { detail: 'Upload a PDF, PNG or JPEG file.' }),
  });

  fireEvent.change(await screen.findByLabelText('Upload route map'), {
    target: { files: [new File(['hi'], 'notes.txt')] },
  });

  expect(await screen.findByRole('alert')).toHaveTextContent('Upload a PDF, PNG or JPEG file.');
});

test('removes an uploaded file', async () => {
  const calls = renderPanel({
    'DELETE /api/v1/applications/7/attachments/3': () => new Response(null, { status: 204 }),
  });

  fireEvent.click(await screen.findByRole('button', { name: 'Remove' }));

  await screen.findByText('Every event needs one.');
  expect(calls).toContainEqual({
    method: 'DELETE',
    url: '/api/v1/applications/7/attachments/3',
    body: undefined,
  });
});

test('shows a refused submit against the missing document', async () => {
  renderPanel(
    {},
    { errors: { 'attachments.INSURANCE_CERTIFICATE': 'Upload the certificate of insurance.' } },
  );

  const upload = await screen.findByLabelText('Upload certificate of insurance');
  expect(upload).toHaveAttribute('aria-invalid', 'true');
  expect(upload).toHaveAccessibleDescription('Upload the certificate of insurance.');
});

test('cannot change documents once the application is locked', async () => {
  renderPanel({}, { application: { ...application, editable: false } });

  expect(await screen.findByRole('link', { name: 'plan.pdf' })).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Remove' })).not.toBeInTheDocument();
  expect(screen.queryByLabelText(/upload/i)).not.toBeInTheDocument();
});
