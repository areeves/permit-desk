import type { EventType, FlagName, Status } from '../../api/applications';
import type { DepartmentReview } from '../../api/coordinator';

export const statusLabels: Record<Status, string> = {
  DRAFT: 'Draft',
  SUBMITTED: 'Submitted',
  IN_REVIEW: 'In review',
  CHANGES_REQUESTED: 'Changes requested',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  ISSUED: 'Permit issued',
  WITHDRAWN: 'Withdrawn',
};

export const reviewStatusLabels: Record<DepartmentReview['status'], string> = {
  PENDING: 'Waiting for a decision',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  CHANGES_REQUESTED: 'Changes requested',
};

export const eventTypeLabels: Record<EventType, string> = {
  STREET_FAIR: 'Street fair',
  RACE: 'Race or run',
  FILM_SHOOT: 'Film shoot',
  PARADE: 'Parade',
  FESTIVAL: 'Festival',
  OTHER: 'Other',
};

export const flagLabels: Record<FlagName, string> = {
  roadClosure: 'Closes a road',
  alcohol: 'Serves alcohol',
  foodVendors: 'Has food vendors',
  amplifiedSound: 'Uses amplified sound',
  tents: 'Uses tents or canopies',
  openFlame: 'Uses open flame',
};

export function formatSize(bytes: number): string {
  if (bytes < 1024) {
    return `${bytes} bytes`;
  }
  return bytes < 1024 * 1024
    ? `${Math.round(bytes / 1024)} KB`
    : `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export function formatDateTime(iso: string | null): string {
  return iso ? new Date(iso).toLocaleString() : 'Not set';
}

/** A calendar day sent as YYYY-MM-DD, shown the same in every time zone. */
export function formatDay(day: string): string {
  const [year, month, date] = day.split('-').map(Number);
  return new Date(Date.UTC(year, month - 1, date)).toLocaleDateString(undefined, {
    dateStyle: 'long',
    timeZone: 'UTC',
  });
}

export function formatMoney(amount: number): string {
  return amount.toLocaleString('en-US', { style: 'currency', currency: 'USD' });
}
