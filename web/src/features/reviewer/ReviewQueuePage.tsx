import Alert from '@mui/material/Alert';
import CircularProgress from '@mui/material/CircularProgress';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useQuery } from '@tanstack/react-query';
import { listReviewQueue } from '../../api/reviewer';
import EventQueueTable from '../../components/EventQueueTable';

export default function ReviewQueuePage() {
  const queue = useQuery({ queryKey: ['reviewer', 'queue'], queryFn: listReviewQueue });

  return (
    <Stack spacing={2}>
      <Typography component="h2" variant="h5">
        Waiting for your department
      </Typography>
      {queue.isPending && <CircularProgress aria-label="Loading queue" />}
      {queue.isError && <Alert severity="error">Could not load the queue.</Alert>}
      {queue.data?.length === 0 && <Typography>Nothing is waiting for your decision.</Typography>}
      {queue.data && queue.data.length > 0 && (
        <EventQueueTable label="Applications waiting for your department" items={queue.data} />
      )}
    </Stack>
  );
}
