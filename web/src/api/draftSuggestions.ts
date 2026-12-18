import type { EventType, FlagName } from './applications';
import { apiRequest } from './http';

export interface Extracted<T> {
  value: T;
  /** The words in the description that the value came from, when the model could say. */
  source: string | null;
}

type Maybe<T> = Extracted<T> | null;

export interface Suggestion extends Record<FlagName, Maybe<boolean>> {
  eventName: Maybe<string>;
  eventType: Maybe<EventType>;
  venueId: Maybe<number>;
  unmatchedVenue: Maybe<string>;
  eventDate: Maybe<string>;
  expectedAttendance: Maybe<number>;
}

export type SuggestedField =
  FlagName | 'eventName' | 'eventType' | 'venueId' | 'expectedAttendance';

export interface DraftSuggestions {
  status: 'NONE' | 'PENDING' | 'DONE' | 'FAILED';
  id: number | null;
  suggestion: Suggestion | null;
  /** Fields that hold a suggestion nobody has checked yet. */
  unchecked: SuggestedField[];
}

const url = (applicationId: number) => `/api/v1/applications/${applicationId}/draft-suggestions`;

export const getSuggestions = (applicationId: number) =>
  apiRequest<DraftSuggestions>('GET', url(applicationId));
export const requestSuggestions = (applicationId: number, description: string, timeZone: string) =>
  apiRequest<DraftSuggestions>('POST', url(applicationId), { description, timeZone });
export const markChecked = (applicationId: number, id: number, fields: SuggestedField[]) =>
  apiRequest<DraftSuggestions>('POST', `${url(applicationId)}/checked`, { id, fields });
