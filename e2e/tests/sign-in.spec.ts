import { config } from '../../demo/src/config.js';
import { accounts } from '../../demo/src/people.js';
import { expect, test } from '../src/fixtures.js';

test.describe('Sign in', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await expect(page.getByRole('heading', { name: 'Sign in' })).toBeVisible();
  });

  test('the sign-in page has no serious accessibility problems', async ({ a11y }) => {
    await a11y.scan('Sign-in page');
  });

  test('a wrong password is announced as an alert', async ({ page, a11y }) => {
    await page.getByLabel('Email').fill(accounts.applicant);
    await page.getByLabel('Password').fill('not-the-password');
    await page.getByRole('button', { name: 'Sign in' }).click();

    await expect(page.getByRole('alert')).toHaveText('That email and password do not match.');
    await a11y.scan('Sign-in page after a refused sign-in');
  });

  test('signing in works with the keyboard alone', async ({ page, a11y }) => {
    await page.keyboard.press('Tab');
    await expect(page.getByLabel('Email')).toBeFocused();
    await page.keyboard.type(accounts.applicant);

    await page.keyboard.press('Tab');
    await expect(page.getByLabel('Password')).toBeFocused();
    await page.keyboard.type(config.password);

    await page.keyboard.press('Tab');
    await expect(page.getByRole('button', { name: 'Sign in' })).toBeFocused();
    await page.keyboard.press('Enter');

    await expect(page.getByRole('button', { name: 'Sign out' })).toBeVisible();
    await expect(page.getByText('Signed in as')).toContainText('Applicant');
    await a11y.scan('Applicant: start page');
  });
});
