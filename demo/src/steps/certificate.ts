import type { Locator } from 'playwright';
import { config } from '../config.js';
import type { Recorder } from '../recorder.js';

const answers = /Certificate check finished|could not be read|did not finish/;

/**
 * Waits until the certificate check inside `scope` has answered, and returns what the page says.
 * A slow answer is recorded as a wait, so the finished video speeds it up. Throws when the check
 * could not read the certificate, because the sample certificate always has a text layer.
 */
export async function waitForCheck(rec: Recorder, scope: Locator): Promise<string> {
  const answer = scope.getByRole('status').filter({ hasText: answers });
  if (!(await answer.isVisible())) {
    await rec.beginWait('Model working');
    try {
      await answer.waitFor({ timeout: config.aiTimeoutMs });
    } finally {
      await rec.endWait();
    }
  }
  const text = (await answer.innerText()).trim();
  if (!text.startsWith('Certificate check finished')) {
    throw new Error(
      `The certificate check gave no answer (the page says: "${text}"). ` +
        'Check the logs of the api and ollama services.',
    );
  }
  return text;
}

/** True when the check found nothing to flag. */
export const isClear = (answer: string): boolean => answer.includes('Nothing to flag');
