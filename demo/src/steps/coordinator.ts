import type { Locator } from 'playwright';
import type { Recorder } from '../recorder.js';
import { waitForCheck } from './certificate.js';

/**
 * Opens the submitted application from the queue, shows its certificate check, and sends it to
 * the departments the rules suggested. Returns their names, because the reviewers to sign in as
 * depend on them.
 */
export async function routeApplication(rec: Recorder, id: number): Promise<string[]> {
  const { page } = rec;
  await rec.say('The coordinator sees the submitted application in the queue');
  await page.getByRole('table', { name: 'Applications waiting for routing' }).waitFor();
  await rec.hold(2000);
  await rec.click(page.locator(`a[href="/applications/${id}"]`));

  await readCertificateCheck(rec);

  await rec.say('Routing rules suggest departments, and say why. The coordinator confirms.');
  const departments = page.getByRole('region', {
    name: 'Departments to review it',
  });
  await departments.waitFor();
  await rec.reveal(departments);
  await rec.shot('3-routing', departments);
  await rec.hold(3500);

  const chosen = await checkedDepartments(departments);
  if (chosen.length === 0) {
    throw new Error('No routing rule applied to the demo application, so nobody can review it.');
  }
  await rec.click(page.getByRole('button', { name: 'Send to review' }));
  await page.getByRole('region', { name: 'Department reviews' }).waitFor();
  await rec.hold(1800);
  return chosen;
}

/** The coordinator sees the same check the applicant saw. It informs the decision, not makes it. */
async function readCertificateCheck(rec: Recorder): Promise<void> {
  const section = rec.page.getByRole('region', { name: 'Certificate check' });
  await section.waitFor();
  await rec.say('The coordinator sees the check too. A person still reads the certificate.');
  await rec.reveal(section);
  await waitForCheck(rec, section);
  await rec.reveal(section);
  await rec.hold(3000);
}

/** The department names with a ticked box, without the "(suggested: ...)" reasons. */
async function checkedDepartments(section: Locator): Promise<string[]> {
  const labels = section.locator('label');
  const names: string[] = [];
  for (let index = 0; index < (await labels.count()); index++) {
    const label = labels.nth(index);
    if (await label.getByRole('checkbox').isChecked()) {
      names.push((await label.innerText()).split(' (suggested')[0].trim());
    }
  }
  return names;
}

/** The approved application is in its own list; issuing the permit ends the process. */
export async function issuePermit(rec: Recorder, id: number): Promise<void> {
  const { page } = rec;
  await rec.say('Every department approved, so the coordinator can issue the permit');
  const approved = page.getByRole('table', {
    name: 'Approved applications waiting for a permit',
  });
  await approved.waitFor();
  await rec.reveal(approved);
  await rec.hold(2000);
  await rec.click(approved.locator(`a[href="/applications/${id}"]`));

  await rec.click(page.getByRole('button', { name: 'Issue permit' }));
  const issued = page.getByText('The permit has been issued.');
  const refused = page.getByRole('alert').filter({ hasText: /cannot be issued|Could not issue/ });
  await issued.or(refused).waitFor();
  if (await refused.isVisible()) {
    throw new Error(
      `The permit was refused: ${await refused.innerText()} ` +
        'An earlier run may hold a permit for the same slot. Run `docker compose down -v` to start clean.',
    );
  }
  await rec.reveal(issued);
  await rec.shot('5-permit-issued', issued);
  await rec.hold(2500);
}
