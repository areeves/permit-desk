import Alert from '@mui/material/Alert';
import CircularProgress from '@mui/material/CircularProgress';
import Link from '@mui/material/Link';
import Stack from '@mui/material/Stack';
import { useQuery } from '@tanstack/react-query';
import { Link as RouterLink, useParams } from 'react-router';
import { getApplication, listVenues } from '../../api/applications';
import { ApiError } from '../../api/http';
import ApplicationEditor from './ApplicationEditor';
import ChangeRequest from './ChangeRequest';
import HistoryList from './HistoryList';

export default function ApplicationPage() {
  const { id = '' } = useParams();
  const application = useQuery({
    queryKey: ['application', id],
    queryFn: () => getApplication(id),
  });
  const venues = useQuery({ queryKey: ['venues'], queryFn: listVenues, staleTime: Infinity });

  const notFound = application.error instanceof ApiError && application.error.status === 404;

  return (
    <Stack spacing={3}>
      <Link component={RouterLink} to="/" sx={{ alignSelf: 'flex-start' }}>
        Back to your applications
      </Link>
      {(application.isPending || venues.isPending) && <CircularProgress aria-label="Loading" />}
      {notFound && <Alert severity="warning">There is no such application.</Alert>}
      {(application.isError && !notFound) || venues.isError ? (
        <Alert severity="error">Could not load this application.</Alert>
      ) : null}
      {application.data && venues.data && (
        <>
          {application.data.status === 'CHANGES_REQUESTED' && (
            <ChangeRequest id={application.data.id} version={application.data.version} />
          )}
          <ApplicationEditor application={application.data} venues={venues.data} />
          <HistoryList id={application.data.id} version={application.data.version} />
        </>
      )}
    </Stack>
  );
}
