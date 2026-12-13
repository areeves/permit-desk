import Alert from '@mui/material/Alert';
import Button from '@mui/material/Button';
import Chip from '@mui/material/Chip';
import CircularProgress from '@mui/material/CircularProgress';
import Link from '@mui/material/Link';
import Stack from '@mui/material/Stack';
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import Typography from '@mui/material/Typography';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link as RouterLink, useNavigate } from 'react-router';
import { createApplication, listApplications } from '../../api/applications';
import { formatDateTime, statusLabels } from './labels';

export default function ApplicationList() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const applications = useQuery({ queryKey: ['applications'], queryFn: listApplications });
  const create = useMutation({
    mutationFn: createApplication,
    onSuccess: async (created) => {
      await queryClient.invalidateQueries({ queryKey: ['applications'] });
      await navigate(`/applications/${created.id}`);
    },
  });

  return (
    <Stack spacing={2}>
      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography component="h2" variant="h5">
          Your applications
        </Typography>
        <Button variant="contained" onClick={() => create.mutate()} disabled={create.isPending}>
          New application
        </Button>
      </Stack>
      {create.isError && <Alert severity="error">Could not start a new application.</Alert>}
      {applications.isPending && <CircularProgress aria-label="Loading applications" />}
      {applications.isError && <Alert severity="error">Could not load your applications.</Alert>}
      {applications.data?.length === 0 && (
        <Typography>You have no applications yet. Start one to apply for a permit.</Typography>
      )}
      {applications.data && applications.data.length > 0 && (
        <Table aria-label="Your applications">
          <TableHead>
            <TableRow>
              <TableCell>Event</TableCell>
              <TableCell>Status</TableCell>
              <TableCell>Starts</TableCell>
              <TableCell>Last changed</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {applications.data.map((application) => (
              <TableRow key={application.id}>
                <TableCell component="th" scope="row">
                  <Link component={RouterLink} to={`/applications/${application.id}`}>
                    {application.eventName ?? 'Untitled application'}
                  </Link>
                </TableCell>
                <TableCell>
                  <Chip label={statusLabels[application.status]} size="small" />
                </TableCell>
                <TableCell>{formatDateTime(application.eventStart)}</TableCell>
                <TableCell>{formatDateTime(application.updatedAt)}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      )}
    </Stack>
  );
}
