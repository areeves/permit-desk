import { fileURLToPath } from 'node:url';
import { chromium, type Browser, type BrowserContext } from 'playwright';
import { config } from './config.js';

/**
 * With an address, the browser is told where the web app is instead of looking the name up itself.
 * In CI the browser got "connection refused" for a name that a plain request resolved correctly.
 */
export function launch(webAddress?: string): Promise<Browser> {
  const host = new URL(config.baseUrl).hostname;
  const args = ['--no-proxy-server'];
  if (webAddress) args.push(`--host-resolver-rules=MAP ${host} ${webAddress}`);
  return chromium.launch({ executablePath: config.browserPath, args });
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
