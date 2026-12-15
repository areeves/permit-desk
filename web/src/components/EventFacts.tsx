import List from '@mui/material/List';
import ListItem from '@mui/material/ListItem';
import ListItemText from '@mui/material/ListItemText';
import Typography from '@mui/material/Typography';
import type { ReactNode } from 'react';
import { flagNames, type Application } from '../api/applications';
import { flagLabels, formatDateTime } from '../features/applications/labels';

/** The details staff judge an application by. Children add more rows. */
export default function EventFacts({
  application,
  children,
}: {
  application: Application;
  children?: ReactNode;
}) {
  return (
    <section aria-labelledby="facts-heading">
      <Typography id="facts-heading" component="h3" variant="h6">
        The event
      </Typography>
      <List dense>
        <Fact label="Venue" value={application.venueName ?? 'Not set'} />
        <Fact label="Starts" value={formatDateTime(application.eventStart)} />
        <Fact label="Ends" value={formatDateTime(application.eventEnd)} />
        <Fact
          label="Expected attendance"
          value={String(application.expectedAttendance ?? 'Not set')}
        />
        <Fact
          label="Features"
          value={
            flagNames
              .filter((flag) => application[flag])
              .map((flag) => flagLabels[flag])
              .join(', ') || 'None'
          }
        />
        {children}
      </List>
    </section>
  );
}

export function Fact({ label, value }: { label: string; value: string }) {
  return (
    <ListItem disableGutters>
      <ListItemText primary={label} secondary={value} />
    </ListItem>
  );
}
