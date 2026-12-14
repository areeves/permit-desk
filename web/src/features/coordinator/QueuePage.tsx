import Alert from '@mui/material/Alert';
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
import { useQuery } from '@tanstack/react-query';
import { Link as RouterLink } from 'react-router';
import { listQueue } from '../../api/coordinator';
import { formatDateTime } from '../applications/labels';
import { daysUntil, describeTiming, isSoon } from './timing';

export default function QueuePage() {
  const queue = useQuery({ queryKey: ['coordinator', 'queue'], queryFn: listQueue });
  const now = new Date();

  return (
    <Stack spacing={2}>
      <Typography component="h2" variant="h5">
        Waiting to be sent to review
      </Typography>
      {queue.isPending && <CircularProgress aria-label="Loading queue" />}
      {queue.isError && <Alert severity="error">Could not load the queue.</Alert>}
      {queue.data?.length === 0 && <Typography>Nothing is waiting for routing.</Typography>}
      {queue.data && queue.data.length > 0 && (
        <Table aria-label="Applications waiting for routing">
          <TableHead>
            <TableRow>
              <TableCell>Event</TableCell>
              <TableCell>Venue</TableCell>
              <TableCell>Starts</TableCell>
              <TableCell>Attendance</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {queue.data.map((item) => {
              const days = daysUntil(item.eventStart, now);
              return (
                <TableRow key={item.id}>
                  <TableCell component="th" scope="row">
                    <Link component={RouterLink} to={`/applications/${item.id}`}>
                      {item.eventName ?? 'Untitled application'}
                    </Link>
                  </TableCell>
                  <TableCell>{item.venueName ?? 'Not set'}</TableCell>
                  <TableCell>
                    {formatDateTime(item.eventStart)}{' '}
                    <Chip
                      label={describeTiming(days)}
                      size="small"
                      color={isSoon(days) ? 'warning' : 'default'}
                    />
                  </TableCell>
                  <TableCell>{item.expectedAttendance ?? 'Not set'}</TableCell>
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
      )}
    </Stack>
  );
}
