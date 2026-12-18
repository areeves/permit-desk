import { mkdir, writeFile } from 'node:fs/promises';
import { chromium } from 'playwright';
import { config } from './config.js';

// Temporary: which browser settings stop the https upgrade inside the container?
const features =
  'HttpsUpgrades,HttpsFirstBalancedModeAutoEnable,HttpsFirstModeV2,HttpsFirstModeV2ForEngagedSites,HttpsFirstModeV2ForTypicallySecureUsers,HttpsFirstModeIncognito,HttpsFirstBalancedMode';
const base = { executablePath: config.browserPath };
const variants: [string, Parameters<typeof chromium.launch>[0], string][] = [
  ['all https features off', { ...base, args: [`--disable-features=${features}`] }, config.baseUrl],
  ['trailing dot', base, 'http://web./'],
  ['explicit port', base, 'http://web:80/'],
  ['policy', base, config.baseUrl],
];

for (const [name, options, url] of variants) {
  if (name === 'policy') {
    for (const dir of ['/etc/chromium/policies/managed', '/etc/opt/chrome/policies/managed']) {
      await mkdir(dir, { recursive: true });
      await writeFile(
        `${dir}/demo.json`,
        JSON.stringify({ HttpsOnlyMode: 'disallowed', HttpsUpgradesEnabled: false }),
      );
    }
  }
  try {
    const browser = await chromium.launch(options);
    const page = await browser.newPage();
    page.on('requestfailed', (request) =>
      console.log(`  failed: ${request.url()} ${request.failure()?.errorText}`),
    );
    const result = await page
      .goto(url, { timeout: 15_000 })
      .then((response) => `status ${response?.status()}`)
      .catch((error: Error) => error.message.split('\n')[0]);
    console.log(`Probe ${name}: ${result}`);
    await browser.close();
  } catch (error) {
    console.log(`Probe ${name}: could not launch: ${(error as Error).message.split('\n')[0]}`);
  }
}
