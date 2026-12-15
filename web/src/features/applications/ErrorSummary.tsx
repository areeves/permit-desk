import Alert from '@mui/material/Alert';
import AlertTitle from '@mui/material/AlertTitle';
import Link from '@mui/material/Link';
import { useEffect, useRef } from 'react';
import { errorTargetId } from './errorTarget';

/**
 * Every problem from a refused submit, each linking to where it is fixed. Takes focus when it
 * appears, so keyboard and screen reader users hear it.
 */
export default function ErrorSummary({ errors }: { errors: Record<string, string> }) {
  const summary = useRef<HTMLDivElement>(null);

  useEffect(() => summary.current?.focus(), [errors]);

  return (
    <Alert ref={summary} severity="error" tabIndex={-1}>
      <AlertTitle>Fix these before submitting</AlertTitle>
      <ul>
        {Object.entries(errors).map(([key, message]) => (
          <li key={key}>
            <Link
              color="inherit"
              sx={{ display: 'inline-block', py: 0.5 }}
              href={`#${errorTargetId(key)}`}
              onClick={(event) => {
                event.preventDefault();
                document.getElementById(errorTargetId(key))?.focus();
              }}
            >
              {message}
            </Link>
          </li>
        ))}
      </ul>
    </Alert>
  );
}
