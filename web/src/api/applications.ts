import { apiRequest, apiUpload } from './http';

export type Status =
  | 'DRAFT'
  | 'SUBMITTED'
  | 'IN_REVIEW'
  | 'CHANGES_REQUESTED'
  | 'APPROVED'
  | 'REJECTED'
  | 'ISSUED'
  | 'WITHDRAWN';

export type EventType = 'STREET_FAIR' | 'RACE' | 'FILM_SHOOT' | 'PARADE' | 'FESTIVAL' | 'OTHER';

export const flagNames = [
  'roadClosure',
  'alcohol',
  'foodVendors',
  'amplifiedSound',
  'tents',
  'openFlame',
] as const;
export type FlagName = (typeof flagNames)[number];

/** The details an applicant fills in. Null means not filled in yet. */
export interface Fields extends Record<FlagName, boolean> {
  eventName: string | null;
  eventType: EventType | null;
  venueId: number | null;
  organizerName: string | null;
  organizerEmail: string | null;
  organizerPhone: string | null;
  setupStart: string | null;
  eventStart: string | null;
  eventEnd: string | null;
  teardownEnd: string | null;
  expectedAttendance: number | null;
}

export interface Application extends Fields {
  id: number;
  version: number;
  /** Goes up each time the applicant resubmits. */
  revision: number;
  status: Status;
  editable: boolean;
  withdrawable: boolean;
  venueName: string | null;
  venuePark: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface Summary {
  id: number;
  eventName: string | null;
  status: Status;
  eventStart: string | null;
  updatedAt: string;
}

export interface Venue {
  id: number;
  name: string;
  park: boolean;
}

export interface HistoryEntry {
  at: string;
  actorType: 'PERSON' | 'SYSTEM' | 'AI';
  actorName: string | null;
  action:
    | 'CREATED'
    | 'SUBMITTED'
    | 'ROUTED'
    | 'WITHDRAWN'
    | 'REVIEW_APPROVED'
    | 'REVIEW_REJECTED'
    | 'CHANGES_REQUESTED'
    | 'RESUBMITTED'
    | 'PERMIT_ISSUED';
  fromStatus: Status | null;
  toStatus: Status;
  comment: string | null;
}

const base = '/api/v1/applications';

export const listApplications = () => apiRequest<Summary[]>('GET', base);
export const getApplication = (id: string | number) =>
  apiRequest<Application>('GET', `${base}/${id}`);
export const createApplication = () => apiRequest<Application>('POST', base, {});
export const updateApplication = (id: number, fields: Fields, version: number) =>
  apiRequest<Application>('PUT', `${base}/${id}`, { ...fields, version });
export const submitApplication = (id: number) =>
  apiRequest<Application>('POST', `${base}/${id}/submit`);
export const withdrawApplication = (id: number) =>
  apiRequest<Application>('POST', `${base}/${id}/withdraw`);
export const listHistory = (id: number) =>
  apiRequest<HistoryEntry[]>('GET', `${base}/${id}/history`);
export const listVenues = () => apiRequest<Venue[]>('GET', '/api/v1/venues');

export type AttachmentKind = 'INSURANCE_CERTIFICATE' | 'SITE_PLAN' | 'ROUTE_MAP';

export interface AttachmentInfo {
  id: number;
  filename: string;
  contentType: string;
  sizeBytes: number;
  uploadedAt: string;
}

/** One kind of document: whether it is needed, why, and what has been uploaded. */
export interface Requirement {
  kind: AttachmentKind;
  label: string;
  required: boolean;
  reason: string | null;
  attachment: AttachmentInfo | null;
}

export const listAttachments = (id: number) =>
  apiRequest<Requirement[]>('GET', `${base}/${id}/attachments`);
export const uploadAttachment = (id: number, kind: AttachmentKind, file: File) => {
  const form = new FormData();
  form.set('kind', kind);
  form.set('file', file);
  return apiUpload<AttachmentInfo>(`${base}/${id}/attachments`, form);
};
export const deleteAttachment = (id: number, attachmentId: number) =>
  apiRequest<void>('DELETE', `${base}/${id}/attachments/${attachmentId}`);
export const attachmentUrl = (id: number, attachmentId: number) =>
  `${base}/${id}/attachments/${attachmentId}/content`;
