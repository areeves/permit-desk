import Alert from '@mui/material/Alert';
import Button from '@mui/material/Button';
import Stack from '@mui/material/Stack';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import type { FormEvent } from 'react';
import { BadCredentialsError, signIn } from '../../api/auth';

export default function SignInForm() {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) => signIn(String(form.get('email')), String(form.get('password'))),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['me'] }),
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    mutation.mutate(new FormData(event.currentTarget));
  }

  return (
    <Stack component="form" onSubmit={submit} spacing={2} sx={{ maxWidth: 360 }}>
      <Typography component="h2" variant="h5">
        Sign in
      </Typography>
      {mutation.isError && (
        <Alert severity="error">
          {mutation.error instanceof BadCredentialsError
            ? 'That email and password do not match.'
            : 'Sign-in is unavailable. Try again shortly.'}
        </Alert>
      )}
      <TextField name="email" type="email" label="Email" autoComplete="username" required />
      <TextField
        name="password"
        type="password"
        label="Password"
        autoComplete="current-password"
        required
      />
      <Button type="submit" variant="contained" disabled={mutation.isPending}>
        Sign in
      </Button>
    </Stack>
  );
}
