import type { Application, HistoryEntry, Requirement } from './applications';
import type { DepartmentReview, QueueItem } from './coordinator';
import { apiRequest } from './http';

export type Decision = 'APPROVE' | 'REJECT' | 'REQUEST_CHANGES';

export interface ReviewDetail {
  application: Application;
  /** This reviewer's department's review. */
  review: DepartmentReview;
  documents: Requirement[];
  history: HistoryEntry[];
}

const base = '/api/v1/reviewer/applications';

export const listReviewQueue = () => apiRequest<QueueItem[]>('GET', base);
export const getReviewDetail = (id: string | number) =>
  apiRequest<ReviewDetail>('GET', `${base}/${id}`);
export const decide = (id: number, decision: Decision, comment: string, revision: number) =>
  apiRequest<ReviewDetail>('POST', `${base}/${id}/decision`, { decision, comment, revision });
export const documentUrl = (id: number, attachmentId: number) =>
  `${base}/${id}/attachments/${attachmentId}/content`;
