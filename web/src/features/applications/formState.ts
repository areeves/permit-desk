import {
  flagNames,
  type Application,
  type EventType,
  type Fields,
  type FlagName,
} from '../../api/applications';

/** Form inputs hold text, so the editable details are kept as strings here. */
export interface FormState extends Record<FlagName, boolean> {
  eventName: string;
  eventType: string;
  venueId: string;
  organizerName: string;
  organizerEmail: string;
  organizerPhone: string;
  setupStart: string;
  eventStart: string;
  eventEnd: string;
  teardownEnd: string;
  expectedAttendance: string;
}

const pad = (n: number) => String(n).padStart(2, '0');

/** ISO instant to the `YYYY-MM-DDTHH:mm` text of a datetime-local input, in local time. */
export function toLocalInput(iso: string | null): string {
  if (!iso) {
    return '';
  }
  const d = new Date(iso);
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

export function fromLocalInput(value: string): string | null {
  return value ? new Date(value).toISOString() : null;
}

export function toFormState(application: Application): FormState {
  return {
    eventName: application.eventName ?? '',
    eventType: application.eventType ?? '',
    venueId: application.venueId === null ? '' : String(application.venueId),
    organizerName: application.organizerName ?? '',
    organizerEmail: application.organizerEmail ?? '',
    organizerPhone: application.organizerPhone ?? '',
    setupStart: toLocalInput(application.setupStart),
    eventStart: toLocalInput(application.eventStart),
    eventEnd: toLocalInput(application.eventEnd),
    teardownEnd: toLocalInput(application.teardownEnd),
    expectedAttendance:
      application.expectedAttendance === null ? '' : String(application.expectedAttendance),
    ...(Object.fromEntries(flagNames.map((flag) => [flag, application[flag]])) as Record<
      FlagName,
      boolean
    >),
  };
}

const text = (value: string) => (value.trim() === '' ? null : value.trim());

export function toFields(form: FormState): Fields {
  return {
    eventName: text(form.eventName),
    eventType: (form.eventType || null) as EventType | null,
    venueId: form.venueId ? Number(form.venueId) : null,
    organizerName: text(form.organizerName),
    organizerEmail: text(form.organizerEmail),
    organizerPhone: text(form.organizerPhone),
    setupStart: fromLocalInput(form.setupStart),
    eventStart: fromLocalInput(form.eventStart),
    eventEnd: fromLocalInput(form.eventEnd),
    teardownEnd: fromLocalInput(form.teardownEnd),
    expectedAttendance: form.expectedAttendance === '' ? null : Number(form.expectedAttendance),
    ...(Object.fromEntries(flagNames.map((flag) => [flag, form[flag]])) as Record<
      FlagName,
      boolean
    >),
  };
}
