import type { Recorder } from '../recorder.js';

/** A short, believable comment for each department. Only a rejection requires one. */
const comments: Record<string, string> = {
  Police: 'Traffic plan and barricades are fine.',
  Transportation: 'The detour is clear. Approved.',
  Fire: 'Tent spacing meets the fire code.',
  Health: 'Vendors must show their food permits on the day.',
  Parks: 'The park will be restored after teardown.',
};

/** One department reads the application and approves it. */
export async function approve(rec: Recorder, department: string, id: number): Promise<void> {
  const { page } = rec;
  await rec.say(`${department} sees only the applications sent to it`);
  await page.getByRole('table', { name: 'Applications waiting for your department' }).waitFor();
  await rec.hold(1800);
  await rec.click(page.locator(`a[href="/applications/${id}"]`));

  await rec.say(`${department} reads the details and the documents, then decides`);
  const decision = page.getByRole('region', { name: 'Your decision' });
  await decision.waitFor();
  await rec.hold(2200);
  await rec.type(decision.getByLabel('Comment'), comments[department] ?? 'Approved.', 14);
  await rec.shot('4-decision', decision);
  await rec.click(page.getByRole('button', { name: 'Approve', exact: true }));
  await page.getByText(`${department}: Approved`).waitFor();
  await rec.reveal(page.getByText(`${department}: Approved`));
  await rec.hold(1800);
}
