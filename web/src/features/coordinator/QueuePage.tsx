import Alert from '@mui/material/Alert';
import CircularProgress from '@mui/material/CircularProgress';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useQuery } from '@tanstack/react-query';
import { listQueue } from '../../api/coordinator';
import EventQueueTable from '../../components/EventQueueTable';

export default function QueuePage() {
  const queue = useQuery({ queryKey: ['coordinator', 'queue'], queryFn: listQueue });

  return (
    <Stack spacing={2}>
      <Typography component="h2" variant="h5">
        Waiting to be sent to review
      </Typography>
      {queue.isPending && <CircularProgress aria-label="Loading queue" />}
      {queue.isError && <Alert severity="error">Could not load the queue.</Alert>}
      {queue.data?.length === 0 && <Typography>Nothing is waiting for routing.</Typography>}
      {queue.data && queue.data.length > 0 && (
        <EventQueueTable label="Applications waiting for routing" items={queue.data} />
      )}
    </Stack>
  );
}
