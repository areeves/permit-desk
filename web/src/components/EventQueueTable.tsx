import Chip from '@mui/material/Chip';
import Link from '@mui/material/Link';
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import { Link as RouterLink } from 'react-router';
import type { QueueItem } from '../api/coordinator';
import { formatDateTime } from '../features/applications/labels';
import { daysUntil, describeTiming, isSoon } from '../features/coordinator/timing';

/** Applications waiting for staff, with events that are close standing out. */
export default function EventQueueTable({ label, items }: { label: string; items: QueueItem[] }) {
  const now = new Date();

  return (
    <Table aria-label={label}>
      <TableHead>
        <TableRow>
          <TableCell>Event</TableCell>
          <TableCell>Venue</TableCell>
          <TableCell>Starts</TableCell>
          <TableCell>Attendance</TableCell>
        </TableRow>
      </TableHead>
      <TableBody>
        {items.map((item) => {
          const days = daysUntil(item.eventStart, now);
          return (
            <TableRow key={item.id}>
              <TableCell component="th" scope="row">
                <Link component={RouterLink} to={`/applications/${item.id}`}>
                  {item.eventName ?? 'Untitled application'}
                </Link>
                {item.clashes ? (
                  <Chip
                    label={`Clashes with ${item.clashes} other ${item.clashes === 1 ? 'application' : 'applications'}`}
                    size="small"
                    color="error"
                    sx={{ ml: 1 }}
                  />
                ) : null}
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
  );
}
