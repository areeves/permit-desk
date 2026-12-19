import { config } from './config.js';
import type { Recorder } from './recorder.js';

/** Signs in on the form the app shows when nobody is signed in. */
export async function signIn(rec: Recorder, email: string): Promise<void> {
  const { page } = rec;
  await page.getByRole('heading', { name: 'Sign in' }).waitFor();
  await rec.type(page.getByLabel('Email'), email);
  await rec.type(page.getByLabel('Password'), config.password);
  await rec.click(page.getByRole('button', { name: 'Sign in' }));
  await page.getByRole('button', { name: 'Sign out' }).waitFor();
}

export async function signOut(rec: Recorder): Promise<void> {
  const { page } = rec;
  await rec.click(page.getByRole('button', { name: 'Sign out' }));
  await page.getByRole('heading', { name: 'Sign in' }).waitFor();
  // The address still names the last application, and the next person would land on it
  // instead of on their own start page.
  await page.goto(config.baseUrl);
  await page.getByRole('heading', { name: 'Sign in' }).waitFor();
}
