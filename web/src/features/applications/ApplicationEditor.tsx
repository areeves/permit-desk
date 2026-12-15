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
import { ApiError } from '../../api/http';
import AttachmentsPanel from './AttachmentsPanel';
import ErrorSummary from './ErrorSummary';
import { errorTargetId } from './errorTarget';
import { toFields, toFormState, type FormState } from './formState';
import { eventTypeLabels, flagLabels, statusLabels } from './labels';

interface Props {
  application: Application;
  venues: Venue[];
}

type FieldName = Exclude<keyof FormState, (typeof flagNames)[number]>;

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

  const save = () =>
    run(
      () => updateApplication(application.id, toFields(form), application.version),
      resubmitting ? 'Changes saved.' : 'Draft saved.',
    );

  const submit = () =>
    run(
      async () => {
        remember(await updateApplication(application.id, toFields(form), application.version));
        return submitApplication(application.id);
      },
      resubmitting ? 'Application resubmitted.' : 'Application submitted.',
    );

  const withdraw = () => {
    setConfirmingWithdraw(false);
    return run(() => withdrawApplication(application.id), 'Application withdrawn.');
  };

  const text = (name: FieldName) => (event: ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) =>
    setForm((current) => ({ ...current, [name]: event.target.value }));

  const field = (name: FieldName, label: string, extra: Record<string, unknown> = {}) => ({
    id: errorTargetId(name),
    name,
    label,
    value: form[name],
    onChange: text(name),
    error: name in errors,
    helperText: errors[name],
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
            <TextField
              {...field('expectedAttendance', 'Expected attendance', { type: 'number' })}
              slotProps={{ htmlInput: { min: 0 } }}
            />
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
                  <FormControlLabel
                    key={flag}
                    label={flagLabels[flag]}
                    control={
                      <Checkbox
                        checked={form[flag]}
                        onChange={(event) =>
                          setForm((current) => ({ ...current, [flag]: event.target.checked }))
                        }
                      />
                    }
                  />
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
