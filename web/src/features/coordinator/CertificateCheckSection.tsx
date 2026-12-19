import { useQuery } from '@tanstack/react-query';
import { getCoordinatorCertificateCheck, pollWhilePending } from '../../api/certificateCheck';
import CertificateCheckResult from '../../components/CertificateCheckResult';

/** What the certificate check found, for the coordinator reading the application. */
export default function CertificateCheckSection({ applicationId }: { applicationId: number }) {
  const query = useQuery({
    queryKey: ['coordinator', 'certificate-check', applicationId],
    queryFn: () => getCoordinatorCertificateCheck(applicationId),
    refetchInterval: (current) => pollWhilePending(current.state.data?.status),
  });

  return (
    <section aria-label="Certificate check">
      <CertificateCheckResult
        check={query.data}
        loadFailed={query.isError}
        audience="coordinator"
        headingLevel="h3"
      />
    </section>
  );
}
