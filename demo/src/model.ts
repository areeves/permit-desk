import type { Browser } from 'playwright';
import { openContext } from './browser.js';
import { config } from './config.js';
import type { EventPlan } from './event.js';
import { accounts } from './people.js';
import { Recorder } from './recorder.js';
import { signIn } from './signin.js';
import { askForSuggestions, startApplication } from './steps/applicant.js';

interface PullProgress {
  status?: string;
  total?: number;
  completed?: number;
  error?: string;
}

/** Downloads the model if it is missing. It prints progress so a long download looks alive. */
export async function pullModel(): Promise<void> {
  console.log(`Checking that ${config.ollamaModel} is downloaded. The first time takes a while.`);
  const response = await fetch(`${config.ollamaBaseUrl}/api/pull`, {
    method: 'POST',
    body: JSON.stringify({ model: config.ollamaModel, stream: true }),
  });
  if (!response.ok || !response.body) {
    throw new Error(`Ollama would not pull ${config.ollamaModel} (status ${response.status}).`);
  }
  let pending = '';
  let lastStatus = '';
  let lastTenth = -1;
  for await (const chunk of response.body as unknown as AsyncIterable<Uint8Array>) {
    pending += Buffer.from(chunk).toString('utf8');
    const lines = pending.split('\n');
    pending = lines.pop() ?? '';
    for (const line of lines.filter(Boolean)) {
      const progress = JSON.parse(line) as PullProgress;
      if (progress.error) {
        throw new Error(`Ollama could not pull ${config.ollamaModel}: ${progress.error}`);
      }
      const tenth = progress.total
        ? Math.floor((10 * (progress.completed ?? 0)) / progress.total)
        : -1;
      if (progress.status !== lastStatus || (tenth !== lastTenth && tenth >= 0)) {
        console.log(`  ${progress.status}${tenth >= 0 ? ` ${tenth * 10}%` : ''}`);
        lastStatus = progress.status ?? '';
        lastTenth = tenth;
      }
    }
  }
}

/**
 * Runs the model step once, out of sight, as a different applicant. The model is then loaded in
 * memory when the recording starts, so the recorded wait is the model thinking and not the
 * model loading. It also fails early, before minutes of video, if the model does not work.
 */
export async function rehearse(browser: Browser, plan: EventPlan): Promise<void> {
  console.log('Warming up the model with one practice request that is not recorded.');
  const context = await openContext(browser);
  try {
    const page = await context.newPage();
    await page.goto(config.baseUrl);
    const rec = new Recorder(page, { pace: 0 });
    await signIn(rec, accounts.rehearsal);
    await startApplication(rec);
    const started = Date.now();
    await askForSuggestions(rec, plan);
    console.log(`The model took ${Math.round((Date.now() - started) / 1000)} seconds.`);
  } finally {
    await context.close();
  }
}
