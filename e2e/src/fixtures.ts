import { test as base, expect } from '@playwright/test';
import { Recorder } from '../../demo/src/recorder.js';
import { failures, scanPage, type Screen } from './accessibility.js';
import { scansAttachment } from './out.js';

interface Scanner {
  /** Scans the page as it is now. Serious and critical findings fail the test when it ends. */
  scan(name: string): Promise<void>;
}

/**
 * `rec` is the demo recorder's driver without the show: no pauses, and the caption bar and
 * pointer are replaced by empty stand-ins, so the scans see only the app.
 */
export const test = base.extend<{ rec: Recorder; a11y: Scanner }>({
  context: async ({ context }, use) => {
    await context.addInitScript(() => {
      window.__demo = { setClean() {}, caption() {}, startTimer() {}, stopTimer() {} };
      // Motion in the middle of a scan can change colors, and so a contrast result.
      addEventListener('DOMContentLoaded', () => {
        const style = document.createElement('style');
        style.textContent =
          '*, *::before, *::after { animation: none !important; transition: none !important; }';
        document.head.append(style);
      });
    });
    await use(context);
  },

  rec: async ({ page }, use) => {
    await use(new Recorder(page, { pace: 0 }));
  },

  a11y: async ({ page }, use, testInfo) => {
    const screens: Screen[] = [];
    await use({
      scan: async (name) => {
        screens.push(await scanPage(page, name));
      },
    });
    await testInfo.attach(scansAttachment, {
      body: JSON.stringify(screens),
      contentType: 'application/json',
    });
    expect(failures(screens), 'Serious or critical accessibility findings').toEqual([]);
  },
});

export { expect };
