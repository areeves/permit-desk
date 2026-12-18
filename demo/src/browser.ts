import { fileURLToPath } from 'node:url';
import { chromium, type Browser, type BrowserContext } from 'playwright';
import { config } from './config.js';

export function launch(): Promise<Browser> {
  return chromium.launch({ executablePath: config.browserPath });
}

/**
 * A fresh browser window of the configured size. With a folder, everything in it is recorded.
 * Every window gets the caption bar and the pointer, so a practice run behaves like the real one.
 */
export async function openContext(browser: Browser, recordTo?: string): Promise<BrowserContext> {
  const size = { width: config.width, height: config.height };
  const context = await browser.newContext({
    viewport: size,
    locale: 'en-US',
    timezoneId: config.timeZone,
    colorScheme: 'light',
    recordVideo: recordTo ? { dir: recordTo, size } : undefined,
  });
  context.setDefaultTimeout(30_000);
  await context.addInitScript({
    path: fileURLToPath(new URL('./overlay.js', import.meta.url)),
  });
  return context;
}
