import Alert from '@mui/material/Alert';
import Button from '@mui/material/Button';
import Checkbox from '@mui/material/Checkbox';
import CircularProgress from '@mui/material/CircularProgress';
import FormControlLabel from '@mui/material/FormControlLabel';
import FormGroup from '@mui/material/FormGroup';
import Link from '@mui/material/Link';
import List from '@mui/material/List';
import ListItem from '@mui/material/ListItem';
import ListItemText from '@mui/material/ListItemText';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link as RouterLink, useParams } from 'react-router';
import {
  confirmRouting,
  getRoutingDetail,
  type Clash,
  type RoutingDetail,
} from '../../api/coordinator';
import type { Status } from '../../api/applications';
import EventFacts from '../../components/EventFacts';
import { formatDateTime, reviewStatusLabels, statusLabels } from '../applications/labels';
import CertificateCheckSection from './CertificateCheckSection';
import CoordinatorHistory from './CoordinatorHistory';
import PermitSection from './PermitSection';

export default function RoutingPage() {
  const { id = '' } = useParams();
  const detail = useQuery({
    queryKey: ['coordinator', 'detail', id],
    queryFn: () => getRoutingDetail(id),
  });

  return (
    <Stack spacing={2}>
      <Link component={RouterLink} to="/">
        Back to the queue
      </Link>
      {detail.isPending && <CircularProgress aria-label="Loading application" />}
      {detail.isError && <Alert severity="error">Could not load this application.</Alert>}
      {detail.data && <Routing detail={detail.data} />}
    </Stack>
  );
}

function Routing({ detail }: { detail: RoutingDetail }) {
  const { application } = detail;
  const queryClient = useQueryClient();
  const [chosen, setChosen] = useState<string[]>(detail.suggestions.map((s) => s.code));
  const send = useMutation({
    mutationFn: () => confirmRouting(application.id, chosen),
    onSuccess: async (updated) => {
      queryClient.setQueryData(['coordinator', 'detail', String(application.id)], updated);
      await queryClient.invalidateQueries({ queryKey: ['coordinator', 'queue'] });
    },
  });
  const waiting = application.status === 'SUBMITTED';
  const toggle = (code: string) =>
    setChosen((current) =>
      current.includes(code) ? current.filter((c) => c !== code) : [...current, code],
    );

  return (
    <Stack spacing={3}>
      <Typography component="h2" variant="h5">
        {application.eventName ?? 'Untitled application'}
      </Typography>
      <EventFacts application={application} />
      <Clashes clashes={detail.clashes} status={application.status} />
      <CertificateCheckSection applicationId={application.id} />
      {waiting ? (
        <section aria-labelledby="routing-heading">
          <Typography id="routing-heading" component="h3" variant="h6">
            Departments to review it
          </Typography>
          {detail.suggestions.length === 0 && (
            <Alert severity="info">
              No routing rule applies to this application. Choose the departments yourself.
            </Alert>
          )}
          <FormGroup>
            {detail.departments.map((department) => {
              const suggestion = detail.suggestions.find((s) => s.code === department.code);
              return (
                <FormControlLabel
                  key={department.code}
                  control={
                    <Checkbox
                      checked={chosen.includes(department.code)}
                      onChange={() => toggle(department.code)}
                    />
                  }
                  label={
                    suggestion
                      ? `${department.name} (suggested: ${suggestion.reasons.join('; ')})`
                      : department.name
                  }
                />
              );
            })}
          </FormGroup>
          {send.isError && (
            <Alert severity="error">Could not send this application to review.</Alert>
          )}
          <Button
            variant="contained"
            sx={{ mt: 2 }}
            disabled={chosen.length === 0 || send.isPending}
            onClick={() => send.mutate()}
          >
            Send to review
          </Button>
        </section>
      ) : (
        <section aria-labelledby="reviews-heading">
          <Typography id="reviews-heading" component="h3" variant="h6">
            Department reviews
          </Typography>
          <List dense>
            {detail.reviews.map((review) => (
              <ListItem key={review.code} disableGutters>
                <ListItemText
                  primary={review.name}
                  secondary={[reviewStatusLabels[review.status], review.comment]
                    .filter(Boolean)
                    .join(': ')}
                />
              </ListItem>
            ))}
          </List>
        </section>
      )}
      {(application.status === 'APPROVED' || application.status === 'ISSUED') && (
        <PermitSection detail={detail} />
      )}
      <CoordinatorHistory id={application.id} version={application.version} />
    </Stack>
  );
}

function Clashes({ clashes, status }: { clashes: Clash[]; status: Status }) {
  return (
    <section aria-labelledby="clashes-heading">
      <Typography id="clashes-heading" component="h3" variant="h6">
        Venue clashes
      </Typography>
      {clashes.length === 0 ? (
        <Typography>No other application uses this venue at these times.</Typography>
      ) : (
        <>
          <Alert severity="warning">
            {clashes.length === 1
              ? '1 other application uses this venue at an overlapping time.'
              : `${clashes.length} other applications use this venue at overlapping times.`}{' '}
            {status === 'SUBMITTED' && 'You can still send this one to review.'}
            {status === 'APPROVED' &&
              'Only a permit that is already issued stops this one from being issued.'}
          </Alert>
          <List dense>
            {clashes.map((clash) => (
              <ListItem key={clash.id} disableGutters>
                <ListItemText
                  primary={
                    <Link component={RouterLink} to={`/applications/${clash.id}`}>
                      {clash.eventName ?? 'Untitled application'}
                    </Link>
                  }
                  secondary={`${statusLabels[clash.status]}, ${formatDateTime(clash.setupStart)} to ${formatDateTime(clash.teardownEnd)}`}
                />
              </ListItem>
            ))}
          </List>
        </>
      )}
    </section>
  );
}
