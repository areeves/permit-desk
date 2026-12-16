import List from '@mui/material/List';
import ListItem from '@mui/material/ListItem';
import ListItemText from '@mui/material/ListItemText';
import Typography from '@mui/material/Typography';
import { useQuery } from '@tanstack/react-query';
import { listHistory, type HistoryEntry } from '../../api/applications';
import { formatDateTime, statusLabels } from './labels';

const verbs: Record<HistoryEntry['action'], string> = {
  CREATED: 'Started',
  SUBMITTED: 'Submitted',
  ROUTED: 'Sent to review',
  WITHDRAWN: 'Withdrawn',
  REVIEW_APPROVED: 'Approved',
  REVIEW_REJECTED: 'Rejected',
  CHANGES_REQUESTED: 'Changes requested',
  RESUBMITTED: 'Resubmitted',
  PERMIT_ISSUED: 'Permit issued',
};

/** The applicant's view of the history of one of their applications. */
export default function HistoryList({ id, version }: { id: number; version: number }) {
  const history = useQuery({ queryKey: ['history', id, version], queryFn: () => listHistory(id) });

  return <HistoryEntries entries={history.data ?? []} />;
}

export function HistoryEntries({
  entries,
  headingLevel = 'h2',
}: {
  entries: HistoryEntry[];
  /** The page's outline decides which level fits. */
  headingLevel?: 'h2' | 'h3';
}) {
  return (
    <section aria-labelledby="history-heading">
      <Typography id="history-heading" component={headingLevel} variant="h6">
        History
      </Typography>
      <List dense>
        {entries.map((entry) => (
          <ListItem key={`${entry.at}-${entry.action}`} disableGutters>
            <ListItemText
              primary={`${verbs[entry.action]} by ${entry.actorName ?? entry.actorType.toLowerCase()}`}
              secondary={
                <>
                  {formatDateTime(entry.at)} · now {statusLabels[entry.toStatus]}
                  {entry.comment && (
                    <Typography component="span" variant="body2" sx={{ display: 'block' }}>
                      Comment: {entry.comment}
                    </Typography>
                  )}
                </>
              }
            />
          </ListItem>
        ))}
      </List>
    </section>
  );
}
