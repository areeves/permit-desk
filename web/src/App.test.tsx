import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { expect, test, vi } from 'vitest';
import App from './App';

function renderApp(response: Response) {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(response));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <App />
    </QueryClientProvider>,
  );
}

test('shows the city name from the API', async () => {
  renderApp(Response.json({ cityName: 'Testville' }));

  expect(await screen.findByText(/film shoot in Testville/)).toBeInTheDocument();
  expect(document.title).toBe('Testville Permit Desk');
});

test('says so when the API fails', async () => {
  renderApp(new Response(null, { status: 500 }));

  expect(await screen.findByRole('alert')).toHaveTextContent('unavailable');
});
