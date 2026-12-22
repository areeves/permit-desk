import type { Browser } from 'playwright';
import { config } from '../config.js';
import { makeDocument } from '../documents.js';
import type { EventPlan } from '../event.js';
import { organizer } from '../people.js';
import type { Recorder } from '../recorder.js';
import { isClear, waitForCheck } from './certificate.js';

/** Starts an application and returns its number, read from the address. */
export async function startApplication(rec: Recorder): Promise<number> {
  const { page } = rec;
  await rec.say('The applicant starts a new application');
  await rec.hold(1200);
  await rec.click(page.getByRole('button', { name: 'New application' }));
  await page.waitForURL(/\/applications\/\d+$/);
  return Number(/\/applications\/(\d+)/.exec(page.url())?.[1]);
}

/** Writes the description, asks the model, and waits for it. Throws if it gives nothing. */
export async function askForSuggestions(rec: Recorder, plan: EventPlan): Promise<void> {
  const { page } = rec;
  await rec.say('Instead of filling in a form, the applicant describes the event in plain words');
  await rec.type(page.getByLabel('Describe your event'), plan.description, 12);
  await rec.hold(800);

  await rec.say('A local AI model reads it and suggests values');
  await rec.click(page.getByRole('button', { name: 'Suggest values' }));
  const done = page.getByRole('status').filter({
    hasText: /Suggestions are ready|Nothing was found|could not be made/,
  });
  await rec.beginWait('Model working');
  try {
    await done.waitFor({ timeout: config.aiTimeoutMs });
  } finally {
    await rec.endWait();
  }
  const outcome = await done.innerText();
  if (!outcome.includes('Suggestions are ready')) {
    throw new Error(
      `The model gave no suggestions (the page says: "${outcome}"). ` +
        'Check the logs of the api and ollama services.',
    );
  }
  await rec.hold(800);
}

/**
 * Accepts each suggestion, then fills in whatever the model left out. Returns what had to be
 * filled in by hand, because a model that read the description well leaves nothing for that.
 */
export async function checkSuggestions(rec: Recorder, plan: EventPlan): Promise<string[]> {
  const { page } = rec;
  await rec.say('Every suggestion is marked until the applicant checks it. People decide.');
  await rec.shot('1-suggestions', page.getByLabel('Event name', { exact: true }));
  const reviewable = page.getByRole('button', {
    name: /^(Looks right|Use this)/,
  });
  for (let guard = 0; guard < 30 && (await reviewable.count()) > 0; guard++) {
    await rec.click(reviewable.first(), { quick: true });
  }
  const byHand = await fillGaps(rec, plan);
  if (byHand.length > 0) {
    await rec.say('The model left some fields empty, so the applicant fills those in');
    await rec.hold(1500);
  }
  return byHand;
}

async function fillGaps(rec: Recorder, plan: EventPlan): Promise<string[]> {
  const { page } = rec;
  const byHand: string[] = [];

  const name = page.getByLabel('Event name');
  if ((await name.inputValue()) === '') {
    byHand.push('event name');
    await rec.type(name, plan.name);
  }
  const type = page.getByLabel('Type of event');
  if ((await type.inputValue()) === '') {
    byHand.push('type of event');
    await rec.reveal(type);
    await type.selectOption({ label: 'Street fair' });
  }
  const venue = page.getByLabel('Venue', { exact: true });
  if ((await venue.inputValue()) === '') {
    byHand.push('venue');
    await rec.reveal(venue);
    await venue.selectOption({ label: plan.venue });
  }
  const attendance = page.getByLabel('Expected attendance');
  if ((await attendance.inputValue()) === '') {
    byHand.push('expected attendance');
    await rec.type(attendance, String(plan.attendance));
  }
  // These two decide which documents are needed and which departments review.
  for (const flag of ['Closes a road', 'Has food vendors']) {
    const box = page.getByRole('checkbox', { name: flag });
    if (!(await box.isChecked())) {
      byHand.push(flag.toLowerCase());
      await rec.click(box);
    }
  }
  return byHand;
}

/** The organizer and the four times, which the model never fills in. */
export async function fillDetails(rec: Recorder, plan: EventPlan): Promise<void> {
  const { page } = rec;
  await rec.say(
    'The applicant adds the organizer and the four times, which the model leaves alone',
  );
  await rec.type(page.getByLabel('Organizer name'), organizer.name);
  await rec.type(page.getByLabel('Organizer email'), organizer.email);
  const { setupStart, eventStart, eventEnd, teardownEnd } = plan.times;
  await rec.fill(page.getByLabel('Setup starts', { exact: true }), setupStart);
  await rec.fill(page.getByLabel('Event starts', { exact: true }), eventStart);
  await rec.fill(page.getByLabel('Event ends', { exact: true }), eventEnd);
  await rec.fill(page.getByLabel('Teardown ends', { exact: true }), teardownEnd);
}

/** Saves, then uploads each document the saved details call for. */
export async function attachDocuments(
  rec: Recorder,
  plan: EventPlan,
  browser: Browser,
): Promise<void> {
  const { page } = rec;
  await rec.say('Saving the draft shows which documents this event needs');
  await rec.click(page.getByRole('button', { name: 'Save draft' }));
  await page.getByText('Draft saved.').waitFor();

  const documents = page.getByRole('region', { name: 'Documents' });
  const missing = documents.getByRole('listitem').filter({ hasText: 'Missing' });
  await missing.first().waitFor();
  await rec.reveal(documents);
  await rec.hold(2200);

  await rec.say('The applicant uploads them');
  const settings = await page.request.get(new URL('/api/v1/config', page.url()).href);
  const { cityName } = (await settings.json()) as { cityName: string };
  for (let guard = 0; guard < 10 && (await missing.count()) > 0; guard++) {
    const label = (await missing.first().locator('p').first().innerText()).trim();
    // Found by its label, because it stops matching `missing` once it has been uploaded.
    const item = documents.getByRole('listitem').filter({ hasText: label });
    const sample = await makeDocument(browser, label, plan, cityName);
    await rec.point(item.locator('label'));
    await item.locator('input[type=file]').setInputFiles({
      name: sample.fileName,
      mimeType: 'application/pdf',
      buffer: sample.buffer,
    });
    await item.getByText('Uploaded', { exact: true }).waitFor();
    await rec.hold(500);
  }
}

/**
 * The certificate check reads the upload in the background, so it is often done by now.
 * It only warns: a flag never stops the applicant from submitting.
 */
export async function showCertificateCheck(rec: Recorder): Promise<void> {
  const { page } = rec;
  const documents = page.getByRole('region', { name: 'Documents' });
  const check = documents.getByRole('heading', { name: 'Certificate check' });
  await rec.say('The AI also reads the certificate and checks it against the application');
  await rec.reveal(check);
  const answer = await waitForCheck(rec, documents);
  await rec.reveal(check);
  await rec.shot('2-certificate-check', check);
  // Four values, each with where it was found, take longer to read than a status line.
  await rec.hold(5000);
  if (!isClear(answer)) {
    await rec.say('Flags are warnings. The applicant can still submit.');
    await rec.hold(2500);
  }
}

/** Submits, and throws with the page's own list of problems if the server refuses. */
export async function submit(rec: Recorder): Promise<void> {
  const { page } = rec;
  await rec.say('With everything checked and attached, the applicant submits');
  await rec.click(page.getByRole('button', { name: 'Submit application' }));
  const accepted = page.getByText('Application submitted.');
  const refused = page.getByRole('alert').filter({ hasText: 'Fix these before submitting' });
  await accepted.or(refused).waitFor();
  if (await refused.isVisible()) {
    throw new Error(`The application was refused: ${await refused.innerText()}`);
  }
  await rec.reveal(accepted);
  await rec.hold(2200);
}

/** The applicant's own view once the permit is issued. */
export async function showOutcome(rec: Recorder, id: number): Promise<void> {
  const { page } = rec;
  await rec.say('Back with the applicant: the permit is issued');
  await page.getByRole('table', { name: 'Your applications' }).waitFor();
  await rec.hold(2200);
  await rec.click(page.locator(`a[href="/applications/${id}"]`));
  await rec.say('The history shows who did what, and when');
  const history = page.getByRole('region', { name: 'History' });
  await history.getByText('Permit issued by').waitFor();
  await rec.reveal(history);
  await rec.shot('6-history', history);
  await rec.hold(4500);
}
