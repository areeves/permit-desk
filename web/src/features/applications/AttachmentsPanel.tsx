import Alert from '@mui/material/Alert';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Chip from '@mui/material/Chip';
import Link from '@mui/material/Link';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { ChangeEvent } from 'react';
import {
  attachmentUrl,
  deleteAttachment,
  listAttachments,
  uploadAttachment,
  type Application,
  type Requirement,
} from '../../api/applications';
import { ApiError } from '../../api/http';
import CertificateCheckPanel from './CertificateCheckPanel';
import { errorTargetId } from './errorTarget';
import { formatDateTime, formatSize } from './labels';

interface Props {
  application: Application;
  /** Problems from a refused submit, keyed like "attachments.SITE_PLAN". */
  errors: Record<string, string>;
}

const hiddenInput = {
  position: 'absolute',
  width: 1,
  height: 1,
  overflow: 'hidden',
  clip: 'rect(0 0 0 0)',
  whiteSpace: 'nowrap',
} as const;

/** The documents an application needs, what has been uploaded, and what is still missing. */
export default function AttachmentsPanel({ application, errors }: Props) {
  const queryClient = useQueryClient();
  const key = ['attachments', application.id];
  const requirements = useQuery({
    queryKey: key,
    queryFn: () => listAttachments(application.id),
  });
  // An uploaded or removed certificate starts or clears its check.
  const refresh = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: key }),
      queryClient.invalidateQueries({ queryKey: ['certificate-check', application.id] }),
    ]);
  const upload = useMutation({
    mutationFn: (args: { kind: Requirement['kind']; file: File }) =>
      uploadAttachment(application.id, args.kind, args.file),
    onSuccess: refresh,
  });
  const remove = useMutation({
    mutationFn: (attachmentId: number) => deleteAttachment(application.id, attachmentId),
    onSuccess: refresh,
  });
  const busy = upload.isPending || remove.isPending;
  const failure = upload.error ?? remove.error;

  function chosen(kind: Requirement['kind']) {
    return (event: ChangeEvent<HTMLInputElement>) => {
      const file = event.target.files?.[0];
      event.target.value = '';
      if (file) {
        remove.reset();
        upload.mutate({ kind, file });
      }
    };
  }

  return (
    <Stack component="section" spacing={2} aria-labelledby="documents-heading">
      <Typography id="documents-heading" component="h3" variant="h6">
        Documents
      </Typography>
      <Typography color="text.secondary">
        PDF, PNG or JPEG files up to 10 MB. Which documents are needed depends on the saved details,
        so save the draft after changing them.
      </Typography>
      {failure && (
        <Alert severity="error">
          {failure instanceof ApiError && failure.problem?.detail
            ? failure.problem.detail
            : 'That did not work. Try again shortly.'}
        </Alert>
      )}
      {requirements.isError && <Alert severity="error">Could not load the documents.</Alert>}
      <Stack component="ul" spacing={2} sx={{ listStyle: 'none', p: 0, m: 0 }}>
        {requirements.data?.map((item) => {
          const key = `attachments.${item.kind}`;
          const problem = item.attachment ? undefined : errors[key];
          const problemId = `${errorTargetId(key)}-error`;
          return (
            <Box component="li" key={item.kind}>
              <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
                <Typography sx={{ fontWeight: 'medium' }}>{item.label}</Typography>
                {item.attachment ? (
                  <Chip label="Uploaded" color="success" size="small" />
                ) : item.required ? (
                  <Chip label="Missing" color="error" size="small" />
                ) : (
                  <Chip label="Not needed" size="small" />
                )}
              </Stack>
              {item.reason && <Typography color="text.secondary">{item.reason}</Typography>}
              {item.attachment && (
                <Typography>
                  <Link href={attachmentUrl(application.id, item.attachment.id)}>
                    {item.attachment.filename}
                  </Link>{' '}
                  ({formatSize(item.attachment.sizeBytes)}, uploaded{' '}
                  {formatDateTime(item.attachment.uploadedAt)})
                </Typography>
              )}
              {problem && (
                <Typography id={problemId} color="error">
                  {problem}
                </Typography>
              )}
              {application.editable && (
                <Stack direction="row" spacing={1} sx={{ mt: 1 }}>
                  <Button
                    component="label"
                    // The file input inside is the one control to focus and announce.
                    role={undefined}
                    tabIndex={-1}
                    variant="outlined"
                    size="small"
                    disabled={busy}
                    sx={{ '&:focus-within': { outline: '2px solid', outlineOffset: 2 } }}
                  >
                    {item.attachment ? 'Replace' : 'Upload'}
                    <input
                      id={errorTargetId(key)}
                      type="file"
                      aria-invalid={problem ? true : undefined}
                      aria-describedby={problem ? problemId : undefined}
                      accept="application/pdf,image/png,image/jpeg"
                      aria-label={`${item.attachment ? 'Replace' : 'Upload'} ${item.label.toLowerCase()}`}
                      style={hiddenInput}
                      disabled={busy}
                      onChange={chosen(item.kind)}
                    />
                  </Button>
                  {item.attachment && (
                    <Button
                      size="small"
                      color="error"
                      disabled={busy}
                      onClick={() => {
                        upload.reset();
                        remove.mutate(item.attachment!.id);
                      }}
                    >
                      Remove
                    </Button>
                  )}
                </Stack>
              )}
              {item.kind === 'INSURANCE_CERTIFICATE' && (
                <CertificateCheckPanel
                  applicationId={application.id}
                  uploaded={Boolean(item.attachment)}
                />
              )}
            </Box>
          );
        })}
      </Stack>
    </Stack>
  );
}
