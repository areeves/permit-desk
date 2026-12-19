import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  getCertificateCheck,
  pollWhilePending,
  repeatCertificateCheck,
} from '../../api/certificateCheck';
import CertificateCheckResult from '../../components/CertificateCheckResult';

/**
 * The applicant's view of the certificate check. It stays mounted when there is no certificate,
 * so the status line already exists when the first answer arrives.
 */
export default function CertificateCheckPanel({
  applicationId,
  uploaded,
}: {
  applicationId: number;
  uploaded: boolean;
}) {
  const queryClient = useQueryClient();
  const key = ['certificate-check', applicationId];
  const query = useQuery({
    queryKey: key,
    queryFn: () => getCertificateCheck(applicationId),
    enabled: uploaded,
    refetchInterval: (current) => pollWhilePending(current.state.data?.status),
  });
  const repeat = useMutation({
    mutationFn: () => repeatCertificateCheck(applicationId),
    onSuccess: (next) => queryClient.setQueryData(key, next),
  });

  return (
    <CertificateCheckResult
      // A removed certificate leaves old data behind, which must not be shown.
      check={uploaded ? query.data : undefined}
      loadFailed={uploaded && query.isError}
      audience="applicant"
      onRepeat={() =>
        repeat.mutateAsync().then(
          () => undefined,
          () => undefined,
        )
      }
      repeating={repeat.isPending}
      repeatFailed={repeat.isError}
    />
  );
}
