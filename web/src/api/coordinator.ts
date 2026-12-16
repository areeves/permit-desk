import { apiRequest } from './http';
import type { Application, HistoryEntry, Status } from './applications';

export interface QueueItem {
  id: number;
  eventName: string | null;
  venueName: string | null;
  eventStart: string | null;
  expectedAttendance: number | null;
  /** How many other applications clash with this one. Only the coordinator's queue sends it. */
  clashes?: number;
}

export interface Clash {
  id: number;
  eventName: string | null;
  status: Status;
  setupStart: string | null;
  teardownEnd: string | null;
}

export interface Department {
  code: string;
  name: string;
}

export interface Suggestion extends Department {
  reasons: string[];
}

export interface DepartmentReview extends Department {
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'CHANGES_REQUESTED';
  comment: string | null;
}

export interface RoutingDetail {
  application: Application;
  suggestions: Suggestion[];
  departments: Department[];
  reviews: DepartmentReview[];
  clashes: Clash[];
}

const base = '/api/v1/coordinator/applications';

export const listQueue = () => apiRequest<QueueItem[]>('GET', base);
export const getRoutingDetail = (id: string | number) =>
  apiRequest<RoutingDetail>('GET', `${base}/${id}`);
export const confirmRouting = (id: number, departments: string[]) =>
  apiRequest<RoutingDetail>('PUT', `${base}/${id}/routing`, { departments });
export const listApproved = () => apiRequest<QueueItem[]>('GET', `${base}/approved`);
export const issuePermit = (id: number) =>
  apiRequest<RoutingDetail>('POST', `${base}/${id}/permit`);
export const listHistory = (id: number) =>
  apiRequest<HistoryEntry[]>('GET', `${base}/${id}/history`);
