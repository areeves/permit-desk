import type { EventType, FlagName, Status } from '../../api/applications';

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

export function formatDateTime(iso: string | null): string {
  return iso ? new Date(iso).toLocaleString() : 'Not set';
}
