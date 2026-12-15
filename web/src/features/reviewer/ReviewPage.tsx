import Alert from '@mui/material/Alert';
import CircularProgress from '@mui/material/CircularProgress';
import Link from '@mui/material/Link';
import List from '@mui/material/List';
import ListItem from '@mui/material/ListItem';
import ListItemText from '@mui/material/ListItemText';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useQuery } from '@tanstack/react-query';
import { Link as RouterLink, useParams } from 'react-router';
import { documentUrl, getReviewDetail, type ReviewDetail } from '../../api/reviewer';
import EventFacts, { Fact } from '../../components/EventFacts';
import { HistoryEntries } from '../applications/HistoryList';
import { formatDateTime, reviewStatusLabels, statusLabels } from '../applications/labels';
import DecisionForm from './DecisionForm';

export default function ReviewPage() {
  const { id = '' } = useParams();
  const detail = useQuery({
    queryKey: ['reviewer', 'detail', id],
    queryFn: () => getReviewDetail(id),
  });

  return (
    <Stack spacing={2}>
      <Link component={RouterLink} to="/" sx={{ alignSelf: 'flex-start' }}>
        Back to the queue
      </Link>
      {detail.isPending && <CircularProgress aria-label="Loading application" />}
      {detail.isError && <Alert severity="error">Could not load this application.</Alert>}
      {detail.data && <Review detail={detail.data} />}
    </Stack>
  );
}

function Review({ detail }: { detail: ReviewDetail }) {
  const { application, review } = detail;
  const uploaded = detail.documents.filter((item) => item.attachment);
  const open = application.status === 'IN_REVIEW' && review.status === 'PENDING';

  return (
    <Stack spacing={3}>
      <Stack direction="row" spacing={2} sx={{ alignItems: 'baseline' }}>
        <Typography component="h2" variant="h5">
          {application.eventName ?? 'Untitled application'}
        </Typography>
        <Typography color="text.secondary">{statusLabels[application.status]}</Typography>
      </Stack>
      <EventFacts application={application}>
        <Fact label="Setup starts" value={formatDateTime(application.setupStart)} />
        <Fact label="Teardown ends" value={formatDateTime(application.teardownEnd)} />
        <Fact
          label="Organizer"
          value={[application.organizerName, application.organizerEmail, application.organizerPhone]
            .filter(Boolean)
            .join(', ')}
        />
      </EventFacts>
      <section aria-labelledby="documents-heading">
        <Typography id="documents-heading" component="h3" variant="h6">
          Documents
        </Typography>
        {uploaded.length === 0 && <Typography>No documents were uploaded.</Typography>}
        <List dense>
          {uploaded.map((item) => (
            <ListItem key={item.kind} disableGutters>
              <ListItemText
                primary={item.label}
                secondary={
                  <Link href={documentUrl(application.id, item.attachment!.id)}>
                    {item.attachment!.filename}
                  </Link>
                }
              />
            </ListItem>
          ))}
        </List>
      </section>
      <Alert severity="info">
        {review.name}: {reviewStatusLabels[review.status]}
        {review.comment && `. ${review.comment}`}
      </Alert>
      {open && <DecisionForm detail={detail} />}
      <HistoryEntries entries={detail.history} />
    </Stack>
  );
}
