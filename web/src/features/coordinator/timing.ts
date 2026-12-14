const dayMs = 24 * 60 * 60 * 1000;

/** An event this many days away or fewer is flagged as soon. */
export const soonDays = 14;

/** Whole days from now until the event starts; null when there is no start date. */
export function daysUntil(start: string | null, now: Date): number | null {
  return start ? Math.ceil((new Date(start).getTime() - now.getTime()) / dayMs) : null;
}

export function describeTiming(days: number | null): string {
  if (days === null) {
    return 'No start date';
  }
  if (days < 0) {
    return 'Already started';
  }
  if (days === 0) {
    return 'Starts today';
  }
  return days === 1 ? 'Starts in 1 day' : `Starts in ${days} days`;
}

export const isSoon = (days: number | null) => days !== null && days <= soonDays;
