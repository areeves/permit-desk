import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import { pickSaturday, planEvent } from './event.js';

const today = new Date(2026, 11, 18);

describe('pickSaturday', () => {
  it('is always a Saturday, between about four and sixteen months ahead', () => {
    for (const random of [0, 0.25, 0.5, 0.99]) {
      const day = pickSaturday(today, () => random);
      const daysAhead = (day.getTime() - Date.UTC(2026, 11, 18)) / 86_400_000;
      assert.equal(day.getUTCDay(), 6);
      assert.ok(daysAhead >= 120 && daysAhead < 610, `${daysAhead} days ahead`);
    }
  });
});

describe('planEvent', () => {
  it('names the same day in the description and in the times', () => {
    const plan = planEvent(today, () => 0);
    const spoken = new Date(`${plan.date}T00:00:00Z`).toLocaleDateString('en-US', {
      weekday: 'long',
      year: 'numeric',
      month: 'long',
      day: 'numeric',
      timeZone: 'UTC',
    });
    assert.ok(plan.description.includes(spoken));
    assert.equal(plan.times.eventStart, `${plan.date}T10:00`);
  });

  it('says what the demo expects to find after the model has read it', () => {
    const plan = planEvent(today, () => 0);
    assert.ok(plan.description.includes(plan.venue));
    assert.ok(plan.description.includes('400'));
  });
});
