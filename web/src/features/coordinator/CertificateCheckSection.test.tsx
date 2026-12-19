import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { expect, test } from 'vitest';
import type { CertificateCheck } from '../../api/certificateCheck';
import { stubApi } from '../../test/fakeApi';
import CertificateCheckSection from './CertificateCheckSection';

const url = '/api/v1/coordinator/applications/7/certificate-check';

function renderSection(body: CertificateCheck) {
  stubApi({ [`GET ${url}`]: () => Response.json(body) });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <CertificateCheckSection applicationId={7} />
    </QueryClientProvider>,
  );
}

test('shows the flags and tells the coordinator to check the certificate itself', async () => {
  renderSection({
    status: 'DONE',
    details: null,
    flags: [
      {
        code: 'DIFFERENT_ORGANIZER',
        message: 'The certificate insures “A”, but the organizer is “B”.',
      },
    ],
  });

  expect(await screen.findByText(/The certificate insures/)).toBeInTheDocument();
  expect(screen.getByText(/The model can misread/)).toBeInTheDocument();
  expect(screen.getByRole('heading', { name: 'Certificate check', level: 3 })).toBeInTheDocument();
});

test('shows nothing at all when there is no certificate', async () => {
  renderSection({ status: 'NONE', details: null, flags: [] });

  expect(await screen.findByRole('status')).toBeEmptyDOMElement();
  expect(screen.queryByRole('heading')).not.toBeInTheDocument();
});

test('does not offer to run a failed check again', async () => {
  renderSection({ status: 'FAILED', details: null, flags: [] });

  expect(await screen.findByText('The certificate check did not finish.')).toBeInTheDocument();
  expect(screen.getByText('Read the certificate yourself.')).toBeInTheDocument();
  expect(screen.queryByRole('button')).not.toBeInTheDocument();
});
