import Button from '@mui/material/Button';
import Stack from '@mui/material/Stack';

interface Props {
  /** What the field is called, so each button has a name of its own. */
  label: string;
  /** Whether the field already shows the suggested value. */
  matches: boolean;
  onUse: () => void;
  onKeep: () => void;
}

export default function SuggestionActions({ label, matches, onUse, onKeep }: Props) {
  if (matches) {
    return (
      <Stack direction="row">
        <Button size="small" aria-label={`Looks right: ${label}`} onClick={onKeep}>
          Looks right
        </Button>
      </Stack>
    );
  }
  return (
    <Stack direction="row" spacing={1}>
      <Button size="small" aria-label={`Use this: ${label}`} onClick={onUse}>
        Use this
      </Button>
      <Button size="small" aria-label={`Keep mine: ${label}`} onClick={onKeep}>
        Keep mine
      </Button>
    </Stack>
  );
}
