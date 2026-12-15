import Alert from '@mui/material/Alert';
import Button from '@mui/material/Button';
import Dialog from '@mui/material/Dialog';
import DialogActions from '@mui/material/DialogActions';
import DialogContent from '@mui/material/DialogContent';
import DialogContentText from '@mui/material/DialogContentText';
import DialogTitle from '@mui/material/DialogTitle';
import Stack from '@mui/material/Stack';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useRef, useState } from 'react';
import { ApiError } from '../../api/http';
import { decide, type Decision, type ReviewDetail } from '../../api/reviewer';

/** Approve, reject or request changes. The last two need a comment. */
export default function DecisionForm({ detail }: { detail: ReviewDetail }) {
  const { application } = detail;
  const key = ['reviewer', 'detail', String(application.id)];
  const queryClient = useQueryClient();
  const [comment, setComment] = useState('');
  const [missing, setMissing] = useState(false);
  const commentInput = useRef<HTMLTextAreaElement>(null);
  const [confirmingReject, setConfirmingReject] = useState(false);
  const send = useMutation({
    mutationFn: (decision: Decision) =>
      decide(application.id, decision, comment, application.revision),
    onSuccess: async (updated) => {
      queryClient.setQueryData(key, updated);
      await queryClient.invalidateQueries({ queryKey: ['reviewer', 'queue'] });
    },
    // A refusal usually means the application moved on, so show it as it is now.
    onError: () => queryClient.invalidateQueries({ queryKey: key }),
  });

  function choose(decision: Decision) {
    const needsComment = decision !== 'APPROVE' && comment.trim() === '';
    setMissing(needsComment);
    if (needsComment) {
      // Focus reads out the field with its error.
      commentInput.current?.focus();
      return;
    }
    if (decision === 'REJECT') {
      setConfirmingReject(true);
    } else {
      send.mutate(decision);
    }
  }

  return (
    <Stack component="section" spacing={2} aria-labelledby="decision-heading">
      <Typography id="decision-heading" component="h3" variant="h6">
        Your decision
      </Typography>
      {send.isError && (
        <Alert severity="error">
          {send.error instanceof ApiError && send.error.problem?.detail
            ? send.error.problem.detail
            : 'That did not work. Try again shortly.'}
        </Alert>
      )}
      <TextField
        label="Comment"
        inputRef={commentInput}
        multiline
        minRows={3}
        value={comment}
        onChange={(event) => setComment(event.target.value)}
        error={missing}
        helperText={
          missing
            ? 'Say why in a comment to reject or request changes.'
            : 'Needed to reject or request changes. The applicant can read it.'
        }
        slotProps={{ htmlInput: { maxLength: 2000 } }}
      />
      <Stack direction="row" spacing={2} sx={{ flexWrap: 'wrap' }}>
        <Button variant="contained" onClick={() => choose('APPROVE')} disabled={send.isPending}>
          Approve
        </Button>
        <Button
          variant="outlined"
          onClick={() => choose('REQUEST_CHANGES')}
          disabled={send.isPending}
        >
          Request changes
        </Button>
        <Button color="error" onClick={() => choose('REJECT')} disabled={send.isPending}>
          Reject
        </Button>
      </Stack>

      <Dialog open={confirmingReject} onClose={() => setConfirmingReject(false)}>
        <DialogTitle>Reject this application?</DialogTitle>
        <DialogContent>
          <DialogContentText>
            Rejecting ends the application for every department. The applicant would need to start a
            new one.
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setConfirmingReject(false)}>Cancel</Button>
          <Button
            color="error"
            onClick={() => {
              setConfirmingReject(false);
              send.mutate('REJECT');
            }}
          >
            Reject application
          </Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}
