import { apiRequest } from './http';
import type { Application } from './applications';

export interface QueueItem {
  id: number;
  eventName: string | null;
  venueName: string | null;
  eventStart: string | null;
  expectedAttendance: number | null;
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
}

const base = '/api/v1/coordinator/applications';

export const listQueue = () => apiRequest<QueueItem[]>('GET', base);
export const getRoutingDetail = (id: string | number) =>
  apiRequest<RoutingDetail>('GET', `${base}/${id}`);
export const confirmRouting = (id: number, departments: string[]) =>
  apiRequest<RoutingDetail>('PUT', `${base}/${id}/routing`, { departments });
