import List from '@mui/material/List';
import ListItem from '@mui/material/ListItem';
import ListItemText from '@mui/material/ListItemText';
import Typography from '@mui/material/Typography';
import { useQuery } from '@tanstack/react-query';
import { listHistory } from '../../api/applications';
import { formatDateTime, statusLabels } from './labels';

const verbs = {
  CREATED: 'Started',
  SUBMITTED: 'Submitted',
  ROUTED: 'Sent to review',
  WITHDRAWN: 'Withdrawn',
} as const;

export default function HistoryList({ id, version }: { id: number; version: number }) {
  const history = useQuery({ queryKey: ['history', id, version], queryFn: () => listHistory(id) });

  return (
    <section aria-labelledby="history-heading">
      <Typography id="history-heading" component="h2" variant="h6">
        History
      </Typography>
      <List dense>
        {history.data?.map((entry) => (
          <ListItem key={`${entry.at}-${entry.action}`} disableGutters>
            <ListItemText
              primary={`${verbs[entry.action]} by ${entry.actorName ?? entry.actorType.toLowerCase()}`}
              secondary={`${formatDateTime(entry.at)} · now ${statusLabels[entry.toStatus]}`}
            />
          </ListItem>
        ))}
      </List>
    </section>
  );
}
