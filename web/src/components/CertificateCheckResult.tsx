import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import CircularProgress from '@mui/material/CircularProgress';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useRef } from 'react';
import type { CertificateCheck, CertificateDetails } from '../api/certificateCheck';
import type { Extracted } from '../api/draftSuggestions';
import { formatDay, formatMoney } from '../features/applications/labels';

interface Props {
  /** Undefined until the first answer arrives, or while there is no certificate. */
  check: CertificateCheck | undefined;
  loadFailed: boolean;
  audience: 'applicant' | 'coordinator';
  /** Which heading level fits where this is shown. */
  headingLevel?: 'h3' | 'h4';
  /** Applicants can ask for a failed check again. Resolves when the request has been sent. */
  onRepeat?: () => Promise<void>;
  repeating?: boolean;
  repeatFailed?: boolean;
}

function summary(check: CertificateCheck | undefined, loadFailed: boolean): string {
  if (loadFailed) {
    return 'Could not load the certificate check.';
  }
  switch (check?.status) {
    case 'PENDING':
      return 'Reading the certificate. This can take up to a minute.';
    case 'FAILED':
      return 'The certificate check did not finish.';
    case 'UNREADABLE':
      return 'The certificate could not be read.';
    case 'DONE': {
      const count = check.flags.length;
      if (count === 0) {
        return 'Certificate check finished. Nothing to flag.';
      }
      return `Certificate check finished. ${count} ${count === 1 ? 'thing' : 'things'} to look at.`;
    }
    default:
      return '';
  }
}

/**
 * What the certificate check found. The first line is a live region that is always present, so a
 * screen reader announces it when the answer changes. Flags are warnings and never block anything.
 */
export default function CertificateCheckResult({
  check,
  loadFailed,
  audience,
  headingLevel = 'h4',
  onRepeat,
  repeating = false,
  repeatFailed = false,
}: Props) {
  const status = useRef<HTMLDivElement>(null);
  const shown = check && check.status !== 'NONE' ? check : undefined;
  const text = summary(shown, loadFailed);

  async function repeat() {
    await onRepeat?.();
    // The button goes away once the check is queued, so focus moves to the new status.
    status.current?.focus();
  }

  return (
    <Stack spacing={1} sx={{ mt: text ? 1 : 0 }}>
      {(shown || loadFailed) && (
        <Typography component={headingLevel} variant="subtitle1" sx={{ fontWeight: 'medium' }}>
          Certificate check
        </Typography>
      )}
      <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
        {shown?.status === 'PENDING' && <CircularProgress size={16} aria-hidden="true" />}
        <div ref={status} role="status" tabIndex={-1}>
          {text}
        </div>
      </Stack>
      {shown?.status === 'PENDING' && (
        <Typography color="text.secondary">
          You can keep working. The result appears here when it is ready.
        </Typography>
      )}
      {shown?.status === 'FAILED' && (
        <Failed audience={audience} onRepeat={onRepeat && repeat} repeating={repeating} />
      )}
      {repeatFailed && (
        <Typography color="error">Could not start the check again. Try again shortly.</Typography>
      )}
      {shown?.status === 'UNREADABLE' && <Typography>{unreadableHelp(audience)}</Typography>}
      {shown?.status === 'DONE' && <Done check={shown} audience={audience} />}
    </Stack>
  );
}

function unreadableHelp(audience: Props['audience']): string {
  return audience === 'applicant'
    ? 'The check only works on PDFs that contain text, not scans or photos. You can still submit this certificate. Staff will read it themselves.'
    : 'The check only works on PDFs that contain text, not scans or photos. Read the certificate yourself.';
}

function Failed({
  audience,
  onRepeat,
  repeating,
}: {
  audience: Props['audience'];
  onRepeat: (() => Promise<void>) | undefined;
  repeating: boolean;
}) {
  if (audience === 'coordinator' || !onRepeat) {
    return <Typography>Read the certificate yourself.</Typography>;
  }
  return (
    <Box>
      <Typography>You can still submit. Staff will read the certificate themselves.</Typography>
      <Button
        variant="outlined"
        size="small"
        sx={{ mt: 1 }}
        disabled={repeating}
        onClick={() => void onRepeat()}
      >
        Check again
      </Button>
    </Box>
  );
}

function Done({ check, audience }: { check: CertificateCheck; audience: Props['audience'] }) {
  return (
    <Stack spacing={1}>
      {check.flags.length > 0 && (
        <>
          <Typography>
            {audience === 'applicant'
              ? 'These are warnings. You can still submit.'
              : 'These are warnings. The model can misread, so check the certificate itself.'}
          </Typography>
          <Box component="ul" sx={{ m: 0, pl: 3 }}>
            {check.flags.map((flag) => (
              <li key={flag.code}>{flag.message}</li>
            ))}
          </Box>
        </>
      )}
      {check.details && <Values details={check.details} />}
    </Stack>
  );
}

function Values({ details }: { details: CertificateDetails }) {
  return (
    <Stack component="dl" spacing={1} sx={{ m: 0 }}>
      <Value label="Insured" found={details.insuredName} show={(name) => name} />
      <Value label="Coverage" found={details.coverageAmount} show={formatMoney} />
      <Value label="Valid from" found={details.validFrom} show={formatDay} />
      <Value label="Valid until" found={details.validUntil} show={formatDay} />
    </Stack>
  );
}

function Value<T>({
  label,
  found,
  show,
}: {
  label: string;
  found: Extracted<T> | null;
  show: (value: T) => string;
}) {
  return (
    <div>
      <Typography component="dt" sx={{ fontWeight: 'medium' }}>
        {label}
      </Typography>
      <Typography component="dd" sx={{ m: 0 }}>
        {found ? show(found.value) : 'Not found'}
      </Typography>
      {found?.source && (
        <Typography component="dd" variant="body2" color="text.secondary" sx={{ m: 0 }}>
          Found in: “{found.source}”
        </Typography>
      )}
    </div>
  );
}
