import { expect, test } from 'vitest';
import { daysUntil, describeTiming, isSoon } from './timing';

const now = new Date('2027-03-01T12:00:00Z');

test('counts days until the event, rounding up', () => {
  expect(daysUntil('2027-03-11T12:00:00Z', now)).toBe(10);
  expect(daysUntil('2027-03-11T18:00:00Z', now)).toBe(11);
  expect(daysUntil(null, now)).toBeNull();
});

test('describes timing in words', () => {
  expect(describeTiming(null)).toBe('No start date');
  expect(describeTiming(-3)).toBe('Already started');
  expect(describeTiming(0)).toBe('Starts today');
  expect(describeTiming(1)).toBe('Starts in 1 day');
  expect(describeTiming(9)).toBe('Starts in 9 days');
});

test('flags events within two weeks as soon', () => {
  expect(isSoon(14)).toBe(true);
  expect(isSoon(15)).toBe(false);
  expect(isSoon(null)).toBe(false);
});
