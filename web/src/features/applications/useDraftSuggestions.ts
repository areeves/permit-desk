import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import {
  getSuggestions,
  markChecked,
  type DraftSuggestions,
  type SuggestedField,
} from '../../api/draftSuggestions';

/**
 * The application's suggestions, plus the fields the applicant has checked on this page. Checks
 * are sent to the server only by `persist`, which callers run after the values are saved.
 */
export function useDraftSuggestions(applicationId: number, enabled: boolean) {
  const queryClient = useQueryClient();
  const key = ['draft-suggestions', applicationId];
  const query = useQuery({
    queryKey: key,
    queryFn: () => getSuggestions(applicationId),
    enabled,
    refetchInterval: (current) => (current.state.data?.status === 'PENDING' ? 2000 : false),
  });
  const [checked, setChecked] = useState<ReadonlySet<SuggestedField>>(new Set());
  const data = query.data;
  const unchecked = (data?.unchecked ?? []).filter((field) => !checked.has(field));

  function check(field: SuggestedField) {
    if (unchecked.includes(field)) {
      setChecked(new Set([...checked, field]));
    }
  }

  async function persist() {
    if (!data?.id) {
      return;
    }
    const fields = data.unchecked.filter((field) => checked.has(field));
    if (fields.length > 0) {
      replace(await markChecked(applicationId, data.id, fields));
    }
  }

  function replace(next: DraftSuggestions) {
    setChecked(new Set());
    queryClient.setQueryData(key, next);
  }

  return { data, unchecked, check, persist, replace, loadFailed: query.isError };
}
