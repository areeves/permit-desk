import Alert from '@mui/material/Alert';
import Button from '@mui/material/Button';
import Typography from '@mui/material/Typography';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useRef } from 'react';
import { issuePermit, type RoutingDetail } from '../../api/coordinator';
import { ApiError } from '../../api/http';

/** Where an approved application becomes a permit, unless one is already issued for its slot. */
export default function PermitSection({ detail }: { detail: RoutingDetail }) {
  const { application } = detail;
  const key = ['coordinator', 'detail', String(application.id)];
  const queryClient = useQueryClient();
  const heading = useRef<HTMLHeadingElement>(null);
  const blockedBy = detail.clashes.filter((clash) => clash.status === 'ISSUED');
  const issue = useMutation({
    mutationFn: () => issuePermit(application.id),
    onSuccess: async (updated) => {
      queryClient.setQueryData(key, updated);
      // The button is about to go, so move focus to somewhere that reads out the result.
      heading.current?.focus();
      await queryClient.invalidateQueries({ queryKey: ['coordinator', 'approved'] });
    },
    // A refusal usually means something changed, so show the application as it is now.
    onError: () => queryClient.invalidateQueries({ queryKey: key }),
  });
  const issued = application.status === 'ISSUED';

  return (
    <section aria-labelledby="permit-heading">
      <Typography id="permit-heading" component="h3" variant="h6" tabIndex={-1} ref={heading}>
        Permit
      </Typography>
      {issued && <Alert severity="success">The permit has been issued.</Alert>}
      {!issued && blockedBy.length > 0 && (
        <Alert severity="error">
          {blockedBy.length === 1
            ? 'A permit is already issued for this venue at an overlapping time, so this one cannot be issued.'
            : 'Permits are already issued for this venue at overlapping times, so this one cannot be issued.'}
        </Alert>
      )}
      {issue.isError && (
        <Alert severity="error">
          {issue.error instanceof ApiError && issue.error.problem?.detail
            ? issue.error.problem.detail
            : 'Could not issue the permit.'}
        </Alert>
      )}
      {!issued && (
        <Button
          variant="contained"
          sx={{ mt: 2 }}
          disabled={blockedBy.length > 0 || issue.isPending}
          onClick={() => issue.mutate()}
        >
          Issue permit
        </Button>
      )}
    </section>
  );
}
