import type { SuggestedField, Suggestion } from '../../api/draftSuggestions';
import type { FormState } from './formState';

/** A suggested value in the form's own terms: text for inputs, a boolean for checkboxes. */
export function formValue(suggestion: Suggestion, field: SuggestedField): string | boolean {
  const value = suggestion[field]?.value ?? '';
  return typeof value === 'boolean' ? value : String(value);
}

/** Puts unchecked suggestions into fields that are empty. A field with a value keeps it. */
export function fillEmpty(
  form: FormState,
  suggestion: Suggestion,
  unchecked: SuggestedField[],
): FormState {
  const filled: Record<string, string | boolean> = {};
  for (const field of unchecked) {
    const current = form[field];
    if (current === '' || current === false) {
      filled[field] = formValue(suggestion, field);
    }
  }
  return { ...form, ...filled };
}

/** `2030-06-12` as words. Read and shown in UTC, so no time zone can move it to another day. */
export function formatSuggestedDate(date: string): string {
  return new Date(`${date}T00:00:00Z`).toLocaleDateString('en-US', {
    dateStyle: 'long',
    timeZone: 'UTC',
  });
}
