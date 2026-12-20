import { defineConfig, devices } from '@playwright/test';
import { config } from '../demo/src/config.js';
import { outDir } from './src/out.js';

export default defineConfig({
  // One database behind the app, and the tests hand an application from one role to the next.
  workers: 1,
  fullyParallel: false,
  forbidOnly: Boolean(process.env.CI),
  retries: 0,
  timeout: 120_000,
  expect: { timeout: 15_000 },
  outputDir: `${outDir}/results`,
  reporter: [['list'], ['./src/summary-reporter.ts']],
  use: {
    baseURL: config.baseUrl,
    actionTimeout: 30_000,
    locale: 'en-US',
    timezoneId: config.timeZone,
    colorScheme: 'light',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [
    {
      name: 'chromium',
      testDir: 'tests',
      use: {
        ...devices['Desktop Chrome'],
        launchOptions: { executablePath: process.env.E2E_BROWSER_PATH },
      },
    },
    // Needs no browser and no running app.
    { name: 'unit', testDir: 'unit' },
  ],
});
