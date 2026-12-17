import Alert from '@mui/material/Alert';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Checkbox from '@mui/material/Checkbox';
import Dialog from '@mui/material/Dialog';
import DialogActions from '@mui/material/DialogActions';
import DialogContent from '@mui/material/DialogContent';
import DialogContentText from '@mui/material/DialogContentText';
import DialogTitle from '@mui/material/DialogTitle';
import FormControl from '@mui/material/FormControl';
import FormControlLabel from '@mui/material/FormControlLabel';
import FormGroup from '@mui/material/FormGroup';
import FormLabel from '@mui/material/FormLabel';
import Stack from '@mui/material/Stack';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useQueryClient } from '@tanstack/react-query';
import { useState, type ChangeEvent } from 'react';
import {
  flagNames,
  submitApplication,
  updateApplication,
  withdrawApplication,
  type Application,
  type Venue,
} from '../../api/applications';
import { requestSuggestions, type SuggestedField } from '../../api/draftSuggestions';
import { ApiError } from '../../api/http';
import AttachmentsPanel from './AttachmentsPanel';
import DescribePanel from './DescribePanel';
import ErrorSummary from './ErrorSummary';
import SuggestionActions from './SuggestionActions';
import { fillEmpty, formatSuggestedDate, formValue } from './suggestionState';
import { useDraftSuggestions } from './useDraftSuggestions';
import { errorTargetId } from './errorTarget';
import { toFields, toFormState, type FormState } from './formState';
import { eventTypeLabels, flagLabels, statusLabels } from './labels';

interface Props {
  application: Application;
  venues: Venue[];
}

type FieldName = Exclude<keyof FormState, (typeof flagNames)[number]>;

const suggestedLabels: Record<SuggestedField, string> = {
  eventName: 'event name',
  eventType: 'type of event',
  venueId: 'venue',
  expectedAttendance: 'expected attendance',
  ...flagLabels,
};

/**
 * The application form. It starts from the saved application and then keeps the typed text
 * itself, so a failed submit does not lose what was typed.
 */
export default function ApplicationEditor({ application, venues }: Props) {
  const queryClient = useQueryClient();
  const [form, setForm] = useState(() => toFormState(application));
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [notice, setNotice] = useState<string | null>(null);
  const [failure, setFailure] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [confirmingWithdraw, setConfirmingWithdraw] = useState(false);
  const readOnly = !application.editable;
  const resubmitting = application.status === 'CHANGES_REQUESTED';
  const isDraft = application.status === 'DRAFT';
  const suggestions = useDraftSuggestions(application.id, isDraft);
  const suggestion = suggestions.data?.suggestion ?? null;

  // Fill empty fields once for each set of suggestions that arrives.
  const [filledFor, setFilledFor] = useState<number | null>(null);
  if (suggestion && suggestions.data?.id && suggestions.data.id !== filledFor) {
    setFilledFor(suggestions.data.id);
    setForm(fillEmpty(form, suggestion, suggestions.unchecked));
  }

  function remember(saved: Application) {
    queryClient.setQueryData(['application', String(saved.id)], saved);
    void queryClient.invalidateQueries({ queryKey: ['applications'] });
    void queryClient.invalidateQueries({ queryKey: ['attachments', saved.id] });
  }

  async function run(action: () => Promise<Application>, success: string | null) {
    setBusy(true);
    setErrors({});
    setNotice(null);
    setFailure(null);
    try {
      remember(await action());
      setNotice(success);
    } catch (error) {
      if (error instanceof ApiError && error.problem?.errors) {
        setErrors(error.problem.errors);
      } else if (error instanceof ApiError && error.status === 409) {
        setFailure(error.message);
      } else {
        setFailure('That did not work. Try again shortly.');
      }
    } finally {
      setBusy(false);
    }
  }

  /** Saves the form first, and only then records which suggestions were checked. */
  async function saveForm() {
    const saved = await updateApplication(application.id, toFields(form), application.version);
    remember(saved);
    await suggestions.persist();
    return saved;
  }

  const suggest = (description: string, timeZone: string) =>
    run(async () => {
      const saved = await saveForm();
      suggestions.replace(await requestSuggestions(application.id, description, timeZone));
      return saved;
    }, null);

  const save = () => run(saveForm, resubmitting ? 'Changes saved.' : 'Draft saved.');

  const submit = () =>
    run(
      async () => {
        await saveForm();
        return submitApplication(application.id);
      },
      resubmitting ? 'Application resubmitted.' : 'Application submitted.',
    );

  const withdraw = () => {
    setConfirmingWithdraw(false);
    return run(() => withdrawApplication(application.id), 'Application withdrawn.');
  };

  const text =
    (name: FieldName) => (event: ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => {
      setForm((current) => ({ ...current, [name]: event.target.value }));
      suggestions.check(name as SuggestedField);
    };

  const isUnchecked = (name: string) => (suggestions.unchecked as string[]).includes(name);

  function describeValue(field: SuggestedField, value: string | boolean): string {
    if (typeof value === 'boolean') {
      return value ? 'yes' : 'no';
    }
    if (field === 'eventType') {
      return eventTypeLabels[value as keyof typeof eventTypeLabels];
    }
    if (field === 'venueId') {
      return venues.find((venue) => String(venue.id) === value)?.name ?? value;
    }
    return value;
  }

  function suggestionText(field: SuggestedField): string | null {
    if (!suggestion || !isUnchecked(field)) {
      return null;
    }
    const value = formValue(suggestion, field);
    const lead = form[field] === value ? 'Suggested, not checked yet' : 'Suggestion';
    const source = suggestion[field]?.source;
    const from = source ? ` From your description: ${source}` : '';
    return `${lead}: ${describeValue(field, value)}.${from}`;
  }

  function actions(field: SuggestedField) {
    if (!suggestion || !isUnchecked(field)) {
      return null;
    }
    const value = formValue(suggestion, field);
    // The buttons disappear once used, so focus goes to the field they belonged to.
    const finish = () => {
      document.getElementById(errorTargetId(field))?.focus();
      suggestions.check(field);
    };
    const use = () => {
      setForm((current) => ({ ...current, [field]: value }));
      finish();
    };
    return (
      <SuggestionActions
        label={suggestedLabels[field]}
        matches={form[field] === value}
        onUse={use}
        onKeep={finish}
      />
    );
  }

  function note(name: FieldName): string | null {
    if (name === 'venueId' && suggestion?.unmatchedVenue) {
      return `Your description mentions ${suggestion.unmatchedVenue.value}, which is not in the venue list.`;
    }
    if (name === 'setupStart' && suggestion?.eventDate) {
      return `Suggested date: ${formatSuggestedDate(suggestion.eventDate.value)}. Enter all four times yourself.`;
    }
    return suggestionText(name as SuggestedField);
  }

  const hasError = (name: string) =>
    name in errors || (`suggestions.${name}` in errors && isUnchecked(name));

  const field = (name: FieldName, label: string, extra: Record<string, unknown> = {}) => ({
    id: errorTargetId(name),
    name,
    label,
    value: form[name],
    onChange: text(name),
    error: hasError(name),
    helperText: [errors[name], note(name)].filter(Boolean).join(' ') || undefined,
    fullWidth: true,
    ...extra,
  });

  const dateField = (name: FieldName, label: string) =>
    field(name, label, { type: 'datetime-local', slotProps: { inputLabel: { shrink: true } } });

  return (
    <Stack spacing={3}>
      <Stack direction="row" spacing={2} sx={{ alignItems: 'baseline' }}>
        <Typography component="h2" variant="h5">
          {application.eventName ?? 'Untitled application'}
        </Typography>
        <Typography color="text.secondary">{statusLabels[application.status]}</Typography>
      </Stack>

      {notice && <Alert severity="success">{notice}</Alert>}
      {failure && <Alert severity="error">{failure}</Alert>}
      {Object.keys(errors).length > 0 && <ErrorSummary errors={errors} />}

      {isDraft && (
        <DescribePanel
          suggestions={suggestions.data}
          uncheckedCount={suggestions.unchecked.length}
          busy={busy}
          onRequest={(description, timeZone) => void suggest(description, timeZone)}
        />
      )}

      <Box
        component="form"
        noValidate
        onSubmit={(event) => {
          event.preventDefault();
          void submit();
        }}
      >
        <Box
          component="fieldset"
          disabled={readOnly || busy}
          sx={{ border: 0, p: 0, m: 0, minInlineSize: 0 }}
        >
          <Stack spacing={2}>
            <TextField {...field('eventName', 'Event name')} />
            {actions('eventName')}
            <TextField
              {...field('eventType', 'Type of event', { select: true })}
              slotProps={{ select: { native: true }, inputLabel: { shrink: true } }}
            >
              <option value="" />
              {Object.entries(eventTypeLabels).map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </TextField>
            {actions('eventType')}
            <TextField
              {...field('venueId', 'Venue', { select: true })}
              slotProps={{ select: { native: true }, inputLabel: { shrink: true } }}
            >
              <option value="" />
              {venues.map((venue) => (
                <option key={venue.id} value={venue.id}>
                  {venue.name}
                </option>
              ))}
            </TextField>
            {actions('venueId')}
            <TextField
              {...field('expectedAttendance', 'Expected attendance', { type: 'number' })}
              slotProps={{ htmlInput: { min: 0 } }}
            />
            {actions('expectedAttendance')}
            <TextField {...field('organizerName', 'Organizer name')} />
            <TextField {...field('organizerEmail', 'Organizer email', { type: 'email' })} />
            <TextField {...field('organizerPhone', 'Organizer phone (optional)')} />
            <TextField {...dateField('setupStart', 'Setup starts')} />
            <TextField {...dateField('eventStart', 'Event starts')} />
            <TextField {...dateField('eventEnd', 'Event ends')} />
            <TextField {...dateField('teardownEnd', 'Teardown ends')} />
            <FormControl component="fieldset">
              <FormLabel component="legend">The event</FormLabel>
              <FormGroup>
                {flagNames.map((flag) => (
                  <Box key={flag}>
                    <FormControlLabel
                      label={flagLabels[flag]}
                      control={
                        <Checkbox
                          checked={form[flag]}
                          slotProps={{
                            input: {
                              id: errorTargetId(flag),
                              'aria-describedby': isUnchecked(flag)
                                ? `suggestion-${flag}`
                                : undefined,
                            },
                          }}
                          onChange={(event) => {
                            setForm((current) => ({ ...current, [flag]: event.target.checked }));
                            suggestions.check(flag);
                          }}
                        />
                      }
                    />
                    {isUnchecked(flag) && (
                      <Box sx={{ pl: 4 }}>
                        <Typography id={`suggestion-${flag}`} variant="body2">
                          {suggestionText(flag)}
                        </Typography>
                        {actions(flag)}
                      </Box>
                    )}
                  </Box>
                ))}
              </FormGroup>
            </FormControl>
          </Stack>
        </Box>

        <Stack direction="row" spacing={2} sx={{ mt: 3 }}>
          {application.editable && (
            <>
              <Button variant="outlined" onClick={() => void save()} disabled={busy}>
                {resubmitting ? 'Save changes' : 'Save draft'}
              </Button>
              <Button type="submit" variant="contained" disabled={busy}>
                {resubmitting ? 'Resubmit application' : 'Submit application'}
              </Button>
            </>
          )}
          {application.withdrawable && (
            <Button color="error" onClick={() => setConfirmingWithdraw(true)} disabled={busy}>
              Withdraw application
            </Button>
          )}
        </Stack>
      </Box>

      <AttachmentsPanel application={application} errors={errors} />

      <Dialog open={confirmingWithdraw} onClose={() => setConfirmingWithdraw(false)}>
        <DialogTitle>Withdraw this application?</DialogTitle>
        <DialogContent>
          <DialogContentText>
            Withdrawing ends the application. You would need to start a new one to apply again.
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setConfirmingWithdraw(false)}>Keep application</Button>
          <Button color="error" onClick={() => void withdraw()}>
            Withdraw
          </Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}
