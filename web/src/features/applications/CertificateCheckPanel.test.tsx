import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { expect, test } from 'vitest';
import type { CertificateCheck } from '../../api/certificateCheck';
import { stubApi } from '../../test/fakeApi';
import CertificateCheckPanel from './CertificateCheckPanel';

const url = '/api/v1/applications/7/certificate-check';

const done: CertificateCheck = {
  status: 'DONE',
  details: {
    insuredName: { value: 'Harbor Lights LLC', source: 'Insured: Harbor Lights LLC' },
    coverageAmount: { value: 500000, source: null },
    validFrom: { value: '2027-01-01', source: null },
    validUntil: null,
  },
  flags: [
    {
      code: 'COVERAGE_BELOW_MINIMUM',
      message: 'Coverage is $500,000, less than the $1,000,000 required.',
    },
    {
      code: 'EXPIRY_NOT_FOUND',
      message: 'Could not find the expiry date on the certificate. Check it by hand.',
    },
  ],
};

function renderPanel(routes: Parameters<typeof stubApi>[0], uploaded = true) {
  const calls = stubApi(routes);
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <CertificateCheckPanel applicationId={7} uploaded={uploaded} />
    </QueryClientProvider>,
  );
  return calls;
}

test('asks for nothing until a certificate is uploaded', () => {
  const calls = renderPanel({}, false);

  expect(calls).toHaveLength(0);
  expect(screen.queryByText('Certificate check')).not.toBeInTheDocument();
});

test('says the certificate is being read, in a status region that is already on the page', async () => {
  renderPanel({
    [`GET ${url}`]: () => Response.json({ status: 'PENDING', details: null, flags: [] }),
  });

  const status = screen.getByRole('status');
  expect(await screen.findByText(/Reading the certificate/)).toBe(status);
});

test('lists each flag and says they are only warnings', async () => {
  renderPanel({ [`GET ${url}`]: () => Response.json(done) });

  expect(
    await screen.findByText('Certificate check finished. 2 things to look at.'),
  ).toBeInTheDocument();
  expect(screen.getByText('These are warnings. You can still submit.')).toBeInTheDocument();
  expect(screen.getAllByRole('listitem').map((item) => item.textContent)).toEqual(
    done.flags.map((flag) => flag.message),
  );
});

test('shows each value that was read, where it came from, and what was not found', async () => {
  renderPanel({ [`GET ${url}`]: () => Response.json(done) });

  expect(await screen.findByText('Harbor Lights LLC')).toBeInTheDocument();
  expect(screen.getByText('Found in: “Insured: Harbor Lights LLC”')).toBeInTheDocument();
  expect(screen.getByText('$500,000.00')).toBeInTheDocument();
  expect(screen.getByText('Not found')).toBeInTheDocument();
});

test('says so when there is nothing to flag', async () => {
  const clean = { ...done, flags: [] };
  renderPanel({ [`GET ${url}`]: () => Response.json(clean) });

  expect(
    await screen.findByText('Certificate check finished. Nothing to flag.'),
  ).toBeInTheDocument();
  expect(screen.queryByRole('list')).not.toBeInTheDocument();
});

test('explains that a scan or photo could not be read, and that submitting is still allowed', async () => {
  renderPanel({
    [`GET ${url}`]: () => Response.json({ status: 'UNREADABLE', details: null, flags: [] }),
  });

  expect(await screen.findByText('The certificate could not be read.')).toBeInTheDocument();
  expect(screen.getByText(/not scans or photos/)).toBeInTheDocument();
  expect(screen.getByText(/You can still submit/)).toBeInTheDocument();
});

test('a failed check can be asked for again, and focus moves to the new status', async () => {
  const calls = renderPanel({
    [`GET ${url}`]: () => Response.json({ status: 'FAILED', details: null, flags: [] }),
    [`POST ${url}`]: () => Response.json({ status: 'PENDING', details: null, flags: [] }),
  });

  fireEvent.click(await screen.findByRole('button', { name: 'Check again' }));

  const status = await screen.findByText(/Reading the certificate/);
  await waitFor(() => expect(status).toHaveFocus());
  expect(calls.some((call) => call.method === 'POST')).toBe(true);
  expect(screen.queryByRole('button', { name: 'Check again' })).not.toBeInTheDocument();
});

test('says when the check could not be loaded', async () => {
  renderPanel({ [`GET ${url}`]: () => new Response(null, { status: 500 }) });

  expect(await screen.findByText('Could not load the certificate check.')).toBeInTheDocument();
});
