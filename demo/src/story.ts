import type { Browser } from 'playwright';
import { config } from './config.js';
import type { EventPlan } from './event.js';
import { accounts, reviewerEmail } from './people.js';
import type { Recorder } from './recorder.js';
import { signIn, signOut } from './signin.js';
import {
  attachDocuments,
  askForSuggestions,
  checkSuggestions,
  fillDetails,
  showCertificateCheck,
  showOutcome,
  startApplication,
  submit,
} from './steps/applicant.js';
import { issuePermit, routeApplication } from './steps/coordinator.js';
import { approve } from './steps/reviewer.js';

/** The whole happy path: one application from description to permit. */
export async function tellStory(rec: Recorder, browser: Browser, plan: EventPlan): Promise<void> {
  const { page } = rec;
  await page.goto(config.baseUrl);
  await rec.say('Permit Desk, a demo with fictional data. AI suggests. People decide.');
  await rec.hold(3500);

  await rec.say('An applicant signs in');
  await signIn(rec, accounts.applicant);
  const id = await startApplication(rec);
  await askForSuggestions(rec, plan);
  await checkSuggestions(rec, plan);
  await fillDetails(rec, plan);
  await attachDocuments(rec, plan, browser);
  await showCertificateCheck(rec);
  await submit(rec);
  await signOut(rec);

  await rec.say('A coordinator signs in');
  await signIn(rec, accounts.coordinator);
  const departments = await routeApplication(rec, id);
  await signOut(rec);

  for (const department of departments) {
    await rec.say(`A reviewer from ${department} signs in`);
    await signIn(rec, reviewerEmail(department));
    await approve(rec, department, id);
    await signOut(rec);
  }

  await rec.say('The coordinator signs in again');
  await signIn(rec, accounts.coordinator);
  await issuePermit(rec, id);
  await signOut(rec);

  await rec.say('The applicant signs in again');
  await signIn(rec, accounts.applicant);
  await showOutcome(rec, id);

  await rec.say('Described, checked, routed, approved, issued. Every decision was a person’s.');
  await rec.hold(4000);
}
