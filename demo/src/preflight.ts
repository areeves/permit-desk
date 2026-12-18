import type { Browser } from 'playwright';
import { lookup } from 'node:dns/promises';
import { config } from './config.js';

const sleep = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

/**
 * Waits until the web app answers, and says what it tried. A refused connection from the browser
 * is otherwise hard to tell apart from a name that does not resolve or a service that is still starting.
 */
export async function waitForWeb(timeoutSeconds = 60): Promise<string | undefined> {
  const url = new URL(config.baseUrl);
  const addresses = await lookup(url.hostname, { all: true }).catch((error: Error) => error);
  console.log(
    `Checking ${config.baseUrl}: ${
      addresses instanceof Error
        ? `name lookup failed (${addresses.message})`
        : addresses.map((entry) => `${entry.address} (IPv${entry.family})`).join(', ')
    }`,
  );

  const proxies = Object.entries(process.env)
    .filter(([key]) => /proxy/i.test(key))
    .map(([key, value]) => `${key}=${value}`);
  console.log(`Proxy settings: ${proxies.join(', ') || 'none'}`);

  const deadline = Date.now() + timeoutSeconds * 1000;
  let lastError = 'no answer';
  while (Date.now() < deadline) {
    try {
      const response = await fetch(config.baseUrl, { signal: AbortSignal.timeout(5_000) });
      console.log(`The web app answered with status ${response.status}.`);
      return addresses instanceof Error
        ? undefined
        : addresses.find((entry) => entry.family === 4)?.address;
    } catch (error) {
      const cause = error instanceof Error ? (error.cause ?? error) : error;
      lastError = cause instanceof Error ? cause.message : String(cause);
      await sleep(2_000);
    }
  }
  throw new Error(
    `The web app at ${config.baseUrl} did not answer in ${timeoutSeconds} s: ${lastError}`,
  );
}

/** Opens the app in a throwaway window and says what happened, so a failure in CI is explained. */
export async function probeBrowser(browser: Browser, address?: string): Promise<void> {
  const targets = [
    config.baseUrl,
    ...(address ? [`http://${address}/`] : []),
    'http://127.0.0.1:1/',
  ];
  const page = await browser.newPage();
  for (const target of targets) {
    const result = await page
      .goto(target, { timeout: 15_000 })
      .then((response) => `status ${response?.status()}`)
      .catch((error: Error) => error.message.split('\n')[0]);
    console.log(`Browser probe ${target}: ${result}`);
  }
  console.log(`Browser version: ${browser.version()}`);
  await page.close();
}
