import Alert from '@mui/material/Alert';
import CircularProgress from '@mui/material/CircularProgress';
import { useQuery } from '@tanstack/react-query';
import { listHistory } from '../../api/coordinator';
import { HistoryEntries } from '../applications/HistoryList';

/** Who did what and when, for an application the coordinator is looking at. */
export default function CoordinatorHistory({ id, version }: { id: number; version: number }) {
  const history = useQuery({
    queryKey: ['coordinator', 'history', id, version],
    queryFn: () => listHistory(id),
  });

  if (history.isPending) {
    return <CircularProgress aria-label="Loading history" />;
  }
  if (history.isError) {
    return <Alert severity="error">Could not load the history.</Alert>;
  }
  return <HistoryEntries entries={history.data} headingLevel="h3" />;
}
