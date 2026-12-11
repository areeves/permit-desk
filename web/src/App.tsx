import Alert from '@mui/material/Alert';
import AppBar from '@mui/material/AppBar';
import CircularProgress from '@mui/material/CircularProgress';
import Container from '@mui/material/Container';
import Toolbar from '@mui/material/Toolbar';
import Typography from '@mui/material/Typography';
import { useQuery } from '@tanstack/react-query';
import { useEffect } from 'react';
import { fetchConfig } from './api/config';

export default function App() {
  const { data, isPending, isError } = useQuery({
    queryKey: ['config'],
    queryFn: fetchConfig,
    staleTime: Infinity,
  });
  const title = data ? `${data.cityName} Permit Desk` : 'Permit Desk';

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
        {isPending && <CircularProgress aria-label="Loading city settings" />}
        {isError && (
          <Alert severity="error">The permit desk is unavailable. Try again shortly.</Alert>
        )}
        {data && (
          <Typography>
            Apply to hold a street fair, race or film shoot in {data.cityName}.
          </Typography>
        )}
      </Container>
    </>
  );
}
