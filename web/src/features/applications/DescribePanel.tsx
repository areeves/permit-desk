import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Stack from '@mui/material/Stack';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useRef, useState } from 'react';
import type { DraftSuggestions } from '../../api/draftSuggestions';

interface Props {
  suggestions: DraftSuggestions | undefined;
  uncheckedCount: number;
  busy: boolean;
  onRequest: (description: string, timeZone: string) => void;
}

function message(suggestions: DraftSuggestions | undefined, uncheckedCount: number): string {
  switch (suggestions?.status) {
    case 'PENDING':
      return 'Reading your description. This can take a minute. You can keep filling in the form.';
    case 'FAILED':
      return 'Suggestions could not be made. Try again, or fill in the form yourself.';
    case 'DONE': {
      const found = Object.values(suggestions.suggestion ?? {}).some((value) => value !== null);
      if (!found) {
        return 'Nothing was found in your description. Fill in the form yourself, or try again with more detail.';
      }
      if (uncheckedCount === 0) {
        return 'No suggestions are left to check.';
      }
      return uncheckedCount === 1
        ? 'Suggestions are ready. 1 field to check.'
        : `Suggestions are ready. ${uncheckedCount} fields to check.`;
    }
    default:
      return '';
  }
}

/** Where an applicant describes their event and hears how the suggestions are going. */
export default function DescribePanel({ suggestions, uncheckedCount, busy, onRequest }: Props) {
  const [description, setDescription] = useState('');
  const status = useRef<HTMLParagraphElement>(null);
  const timeZone = Intl.DateTimeFormat().resolvedOptions().timeZone;
  const pending = suggestions?.status === 'PENDING';
  const blocked = pending || uncheckedCount > 0;

  return (
    <Box component="section" aria-labelledby="describe-heading">
      <Stack spacing={1.5} sx={{ alignItems: 'flex-start' }}>
        <Typography id="describe-heading" component="h3" variant="h6">
          Start from a description
        </Typography>
        <TextField
          label="Describe your event (optional)"
          multiline
          minRows={3}
          fullWidth
          value={description}
          onChange={(event) => setDescription(event.target.value)}
          helperText={`A model suggests values for you to check. Words like "tomorrow" are read in your time zone, ${timeZone}. Asking also saves your draft.`}
          slotProps={{ htmlInput: { maxLength: 5000 } }}
        />
        <Button
          variant="outlined"
          disabled={busy || blocked || description.trim() === ''}
          onClick={() => {
            // The button is disabled while the request runs, which would drop focus.
            status.current?.focus();
            onRequest(description, timeZone);
          }}
        >
          Suggest values
        </Button>
        {/* Always rendered: screen readers only announce changes to a region that already exists. */}
        <Typography ref={status} role="status" tabIndex={-1}>
          {message(suggestions, uncheckedCount)}
        </Typography>
        {uncheckedCount > 0 && (
          <Typography variant="body2">
            You can ask for new suggestions after you check these and save.
          </Typography>
        )}
      </Stack>
    </Box>
  );
}
