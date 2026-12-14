import Alert from '@mui/material/Alert';
import AlertTitle from '@mui/material/AlertTitle';
import { useQuery } from '@tanstack/react-query';
import { listHistory } from '../../api/applications';

/** What a department asked the applicant to change, shown until they resubmit. */
export default function ChangeRequest({ id, version }: { id: number; version: number }) {
  const history = useQuery({ queryKey: ['history', id, version], queryFn: () => listHistory(id) });
  const request = history.data?.findLast((entry) => entry.action === 'CHANGES_REQUESTED');

  if (!request) {
    return null;
  }
  return (
    <Alert severity="warning">
      <AlertTitle>{request.actorName ?? 'A reviewer'} asked for changes</AlertTitle>
      {request.comment}
    </Alert>
  );
}
