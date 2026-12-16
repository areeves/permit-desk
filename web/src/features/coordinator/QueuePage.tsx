import Alert from '@mui/material/Alert';
import CircularProgress from '@mui/material/CircularProgress';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useQuery } from '@tanstack/react-query';
import { listApproved, listQueue } from '../../api/coordinator';
import EventQueueTable from '../../components/EventQueueTable';

export default function QueuePage() {
  const queue = useQuery({ queryKey: ['coordinator', 'queue'], queryFn: listQueue });
  const approved = useQuery({ queryKey: ['coordinator', 'approved'], queryFn: listApproved });

  return (
    <Stack spacing={4}>
      <Stack component="section" spacing={2} aria-labelledby="routing-queue-heading">
        <Typography id="routing-queue-heading" component="h2" variant="h5">
          Waiting to be sent to review
        </Typography>
        {queue.isPending && <CircularProgress aria-label="Loading queue" />}
        {queue.isError && <Alert severity="error">Could not load the queue.</Alert>}
        {queue.data?.length === 0 && <Typography>Nothing is waiting for routing.</Typography>}
        {queue.data && queue.data.length > 0 && (
          <EventQueueTable label="Applications waiting for routing" items={queue.data} />
        )}
      </Stack>
      <Stack component="section" spacing={2} aria-labelledby="permit-queue-heading">
        <Typography id="permit-queue-heading" component="h2" variant="h5">
          Approved and waiting for a permit
        </Typography>
        {approved.isPending && <CircularProgress aria-label="Loading approved applications" />}
        {approved.isError && (
          <Alert severity="error">Could not load the approved applications.</Alert>
        )}
        {approved.data?.length === 0 && (
          <Typography>No approved application is waiting.</Typography>
        )}
        {approved.data && approved.data.length > 0 && (
          <EventQueueTable
            label="Approved applications waiting for a permit"
            items={approved.data}
          />
        )}
      </Stack>
    </Stack>
  );
}
