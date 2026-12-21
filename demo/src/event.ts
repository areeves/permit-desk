/** The event the demo applies for, and every value the script types or expects. */
export interface EventPlan {
  /** What the applicant writes for the model to read. */
  description: string;
  name: string;
  venue: string;
  attendance: number;
  /** `YYYY-MM-DD`. */
  date: string;
  /** Local `YYYY-MM-DDTHH:mm`, the format of a datetime-local input. */
  times: {
    setupStart: string;
    eventStart: string;
    eventEnd: string;
    teardownEnd: string;
  };
}

const DAY_MS = 24 * 60 * 60 * 1000;

/**
 * A Saturday some months ahead. It is random so that a second run, against a database that
 * still holds the first run's permit, does not clash with it and block issuing.
 */
export function pickSaturday(now: Date, random: () => number = Math.random): Date {
  const daysAhead = 120 + Math.floor(random() * 480);
  const day = new Date(
    Date.UTC(now.getFullYear(), now.getMonth(), now.getDate()) + daysAhead * DAY_MS,
  );
  const untilSaturday = (6 - day.getUTCDay() + 7) % 7;
  return new Date(day.getTime() + untilSaturday * DAY_MS);
}

export function planEvent(now: Date = new Date(), random: () => number = Math.random): EventPlan {
  const day = pickSaturday(now, random);
  const date = day.toISOString().slice(0, 10);
  const spoken = day.toLocaleDateString('en-US', {
    weekday: 'long',
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    timeZone: 'UTC',
  });
  return {
    description:
      `We are the Harvest Fair Committee and we want to hold the Harvest Street Fair on ` +
      `Demoux Promenade on ${spoken}. We expect about 400 people. We will close the road for the ` +
      `day and have food vendors. There will be live music with amplified sound. No alcohol.`,
    name: 'Harvest Street Fair',
    venue: 'Demoux Promenade',
    attendance: 400,
    date,
    times: {
      setupStart: `${date}T07:00`,
      eventStart: `${date}T10:00`,
      eventEnd: `${date}T18:00`,
      teardownEnd: `${date}T20:00`,
    },
  };
}
