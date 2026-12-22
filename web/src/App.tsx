import Alert from '@mui/material/Alert';
import AppBar from '@mui/material/AppBar';
import Box from '@mui/material/Box';
import CircularProgress from '@mui/material/CircularProgress';
import Container from '@mui/material/Container';
import Toolbar from '@mui/material/Toolbar';
import Typography from '@mui/material/Typography';
import { useQuery } from '@tanstack/react-query';
import { useEffect } from 'react';
import { Route, Routes } from 'react-router';
import { fetchCurrentUser } from './api/auth';
import { fetchConfig } from './api/config';
import ApplicationList from './features/applications/ApplicationList';
import ApplicationPage from './features/applications/ApplicationPage';
import QueuePage from './features/coordinator/QueuePage';
import RoutingPage from './features/coordinator/RoutingPage';
import SignedIn from './features/identity/SignedIn';
import SignInForm from './features/identity/SignInForm';
import ReviewPage from './features/reviewer/ReviewPage';
import ReviewQueuePage from './features/reviewer/ReviewQueuePage';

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
          <Box component="img" src="/emblem.svg" alt="" sx={{ width: 48, height: 48, mr: 1.5 }} />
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
        {me.data?.role === 'APPLICANT' && (
          <Routes>
            <Route path="/" element={<ApplicationList />} />
            <Route path="/applications/:id" element={<ApplicationPage />} />
            <Route path="*" element={<Alert severity="info">There is no such page.</Alert>} />
          </Routes>
        )}
        {me.data?.role === 'COORDINATOR' && (
          <Routes>
            <Route path="/" element={<QueuePage />} />
            <Route path="/applications/:id" element={<RoutingPage />} />
            <Route path="*" element={<Alert severity="info">There is no such page.</Alert>} />
          </Routes>
        )}
        {me.data?.role === 'REVIEWER' && (
          <Routes>
            <Route path="/" element={<ReviewQueuePage />} />
            <Route path="/applications/:id" element={<ReviewPage />} />
            <Route path="*" element={<Alert severity="info">There is no such page.</Alert>} />
          </Routes>
        )}
        {me.data?.role === 'ADMIN' && (
          <Typography>There are no screens for your role yet.</Typography>
        )}
      </Container>
    </>
  );
}
