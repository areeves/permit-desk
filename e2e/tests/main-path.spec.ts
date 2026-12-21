import type { Locator } from '@playwright/test';
import { planEvent } from '../../demo/src/event.js';
import { accounts, reviewerEmail } from '../../demo/src/people.js';
import { signIn, signOut } from '../../demo/src/signin.js';
import {
  askForSuggestions,
  attachDocuments,
  checkSuggestions,
  fillDetails,
  showCertificateCheck,
  startApplication,
  submit,
} from '../../demo/src/steps/applicant.js';
import { waitForCheck } from '../../demo/src/steps/certificate.js';
import { approve } from '../../demo/src/steps/reviewer.js';
import { expect, test } from '../src/fixtures.js';

/**
 * One application on its way from an applicant to a department's decision. The tests share it, so
 * they run in order, and a failure skips the rest.
 *
 * The applicant steps come from the demo recorder, which drives the same screens. The coordinator
 * and reviewer tests have their own short drivers, because they scan the screen between steps.
 */
test.describe.configure({ mode: 'serial' });

const plan = planEvent();
let applicationId: number;
let departments: string[];

/** The department names with a ticked box, without the "(suggested: ...)" reasons. */
function checkedDepartments(section: Locator): Promise<string[]> {
  return section
    .locator('label')
    .evaluateAll((labels) =>
      labels
        .filter((label) => label.querySelector<HTMLInputElement>('input[type=checkbox]')?.checked)
        .map((label) => (label as HTMLElement).innerText.split(' (suggested')[0].trim()),
    );
}

test('applicant: a refused submit lists each problem and moves focus to the list', async ({
  page,
  rec,
  a11y,
}) => {
  await page.goto('/');
  await signIn(rec, accounts.applicant);
  await expect(page.getByRole('button', { name: 'New application' })).toBeVisible();
  await a11y.scan('Applicant: application list');

  await startApplication(rec);
  await a11y.scan('Applicant: new draft');

  await page.getByRole('button', { name: 'Submit application' }).click();
  const summary = page.getByRole('alert').filter({ hasText: 'Fix these before submitting' });
  await expect(summary).toBeVisible();
  await expect(summary).toBeFocused();

  const firstProblem = summary.getByRole('link').first();
  await expect(firstProblem).toBeVisible();
  await firstProblem.click();
  await expect.poll(() => page.evaluate(() => document.activeElement?.id ?? '')).toMatch(/^input-/);
  await a11y.scan('Applicant: refused submit');
});

test('applicant: describes an event, attaches documents and submits', async ({
  page,
  rec,
  browser,
  a11y,
}) => {
  await page.goto('/');
  await signIn(rec, accounts.applicant);
  applicationId = await startApplication(rec);

  await askForSuggestions(rec, plan);
  await a11y.scan('Applicant: suggestions ready');

  await checkSuggestions(rec, plan);
  await fillDetails(rec, plan);
  await attachDocuments(rec, plan, browser);
  await showCertificateCheck(rec);
  await a11y.scan('Applicant: documents and certificate check');

  await submit(rec);
  await a11y.scan('Applicant: submitted application');
});

test('coordinator: routes the submitted application to departments', async ({
  page,
  rec,
  a11y,
}) => {
  await page.goto('/');
  await signIn(rec, accounts.coordinator);
  const queue = page.getByRole('table', { name: 'Applications waiting for routing' });
  await expect(queue).toBeVisible();
  await a11y.scan('Coordinator: queue');

  await queue.locator(`a[href="/applications/${applicationId}"]`).click();
  await waitForCheck(rec, page.getByRole('region', { name: 'Certificate check' }));
  const suggested = page.getByRole('region', { name: 'Departments to review it' });
  await expect(suggested).toBeVisible();
  departments = await checkedDepartments(suggested);
  expect(departments, 'The routing rules should suggest at least one department').not.toHaveLength(
    0,
  );
  await a11y.scan('Coordinator: routing page');

  await page.getByRole('button', { name: 'Send to review' }).click();
  await expect(page.getByRole('region', { name: 'Department reviews' })).toBeVisible();
  await a11y.scan('Coordinator: sent to review');
});

test('reviewer: sees the application sent to their department and approves it', async ({
  page,
  rec,
  a11y,
}) => {
  const department = departments[0];
  await page.goto('/');
  await signIn(rec, reviewerEmail(department));
  const queue = page.getByRole('table', { name: 'Applications waiting for your department' });
  await expect(queue).toBeVisible();
  await a11y.scan('Reviewer: queue');

  await queue.locator(`a[href="/applications/${applicationId}"]`).click();
  const decision = page.getByRole('region', { name: 'Your decision' });
  await expect(decision).toBeVisible();
  await a11y.scan('Reviewer: decision form');

  await decision.getByLabel('Comment').fill('Approved after reading the details and documents.');
  await page.getByRole('button', { name: 'Approve', exact: true }).click();
  await expect(page.getByText(`${department}: Approved`)).toBeVisible();
  await a11y.scan('Reviewer: after approving');
});

test('reviewers: the other departments approve too', async ({ page, rec }) => {
  await page.goto('/');
  for (const department of departments.slice(1)) {
    await signIn(rec, reviewerEmail(department));
    await approve(rec, department, applicationId);
    await signOut(rec);
  }
});

test('coordinator: issues the permit by keyboard', async ({ page, rec, a11y }) => {
  await page.goto('/');
  await signIn(rec, accounts.coordinator);
  const approved = page.getByRole('table', { name: 'Approved applications waiting for a permit' });
  await expect(approved).toBeVisible();
  await a11y.scan('Coordinator: approved applications');

  await approved.locator(`a[href="/applications/${applicationId}"]`).click();
  const issue = page.getByRole('button', { name: 'Issue permit' });
  await expect(issue).toBeEnabled();
  await a11y.scan('Coordinator: ready to issue');

  await issue.press('Enter');
  await expect(
    page.getByRole('alert').filter({ hasText: 'The permit has been issued.' }),
  ).toBeVisible();
  // The button goes away, so focus must not be lost with it.
  await expect(page.getByRole('heading', { name: 'Permit', exact: true })).toBeFocused();
  await a11y.scan('Coordinator: permit issued');
});

test('applicant: sees that the permit was issued', async ({ page, rec, a11y }) => {
  await page.goto('/');
  await signIn(rec, accounts.applicant);
  const list = page.getByRole('table', { name: 'Your applications' });
  await list.locator(`a[href="/applications/${applicationId}"]`).click();
  await expect(
    page.getByRole('region', { name: 'History' }).getByText('Permit issued by'),
  ).toBeVisible();
  await a11y.scan('Applicant: issued permit');
});
