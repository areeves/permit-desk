import { expect, test } from 'vitest';
import { fromLocalInput, toLocalInput } from './formState';

test('a local date and time survives a round trip through ISO', () => {
  expect(toLocalInput(fromLocalInput('2027-06-01T10:30'))).toBe('2027-06-01T10:30');
});

test('empty values stay empty', () => {
  expect(fromLocalInput('')).toBeNull();
  expect(toLocalInput(null)).toBe('');
});
