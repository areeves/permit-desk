import Alert from '@mui/material/Alert';
import AppBar from '@mui/material/AppBar';
import CircularProgress from '@mui/material/CircularProgress';
import Container from '@mui/material/Container';
import Toolbar from '@mui/material/Toolbar';
import Typography from '@mui/material/Typography';
import { useQuery } from '@tanstack/react-query';
import { useEffect } from 'react';
import { fetchCurrentUser } from './api/auth';
import { fetchConfig } from './api/config';
import SignedIn from './features/identity/SignedIn';
import SignInForm from './features/identity/SignInForm';

export default function App() {
  const config = useQuery({ queryKey: ['config'], queryFn: fetchConfig, staleTime: Infinity });
  const me = useQuery({ queryKey: ['me'], queryFn: fetchCurrentUser });
  const city = config.data?.cityName;
  const title = city ? `${city} Permit Desk` : 'Permit Desk';

  useEffect(() => {
    document.title = title;
  }, [title]);

  return (
    <>
      <AppBar position="static">
        <Toolbar>
          <Typography component="p" variant="h6">
            {title}
          </Typography>
        </Toolbar>
      </AppBar>
      <Container component="main" sx={{ py: 4 }}>
        <Typography component="h1" variant="h4" gutterBottom>
          Special event permits
        </Typography>
        {(config.isPending || me.isPending) && <CircularProgress aria-label="Loading" />}
        {(config.isError || me.isError) && (
          <Alert severity="error">The permit desk is unavailable. Try again shortly.</Alert>
        )}
        {city && (
          <Typography sx={{ mb: 3 }}>
            Apply to hold a street fair, race or film shoot in {city}.
          </Typography>
        )}
        {me.data === null && <SignInForm />}
        {me.data && <SignedIn user={me.data} />}
      </Container>
    </>
  );
}
