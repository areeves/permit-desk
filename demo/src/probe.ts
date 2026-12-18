import { chromium } from 'playwright';
import { config } from './config.js';

// Temporary: which browser settings can reach the web app inside the container?
const variants: Record<string, Parameters<typeof chromium.launch>[0]> = {
  default: { executablePath: config.browserPath },
  'new headless': { executablePath: config.browserPath, channel: 'chromium' },
  'no sandbox': { executablePath: config.browserPath, args: ['--no-sandbox'] },
  'no network service sandbox': {
    executablePath: config.browserPath,
    args: [
      '--disable-features=NetworkServiceSandbox,LocalNetworkAccessChecks,BlockInsecurePrivateNetworkRequests',
    ],
  },
  'single process dns': {
    executablePath: config.browserPath,
    args: ['--disable-async-dns', '--disable-ipv6'],
  },
};

for (const [name, options] of Object.entries(variants)) {
  try {
    const browser = await chromium.launch(options);
    const page = await browser.newPage();
    page.on('requestfailed', (request) =>
      console.log(`  failed: ${request.url()} ${request.failure()?.errorText}`),
    );
    const result = await page
      .goto(config.baseUrl, { timeout: 15_000 })
      .then((response) => `status ${response?.status()}`)
      .catch((error: Error) => error.message.split('\n')[0]);
    console.log(`Probe ${name}: ${result} (${browser.version()})`);
    await browser.close();
  } catch (error) {
    console.log(`Probe ${name}: could not launch: ${(error as Error).message.split('\n')[0]}`);
  }
}
