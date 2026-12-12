import Alert from '@mui/material/Alert';
import Button from '@mui/material/Button';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { signOut, type CurrentUser } from '../../api/auth';

const roleNames: Record<CurrentUser['role'], string> = {
  APPLICANT: 'Applicant',
  COORDINATOR: 'Coordinator',
  REVIEWER: 'Reviewer',
  ADMIN: 'Administrator',
};

export default function SignedIn({ user }: { user: CurrentUser }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: signOut,
    onSuccess: () => queryClient.setQueryData(['me'], null),
  });

  return (
    <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
      <Typography>
        Signed in as {user.displayName} ({roleNames[user.role]}
        {user.department && `, ${user.department}`}).
      </Typography>
      {mutation.isError && <Alert severity="error">Sign-out failed. Try again.</Alert>}
      <Button variant="outlined" onClick={() => mutation.mutate()} disabled={mutation.isPending}>
        Sign out
      </Button>
    </Stack>
  );
}
