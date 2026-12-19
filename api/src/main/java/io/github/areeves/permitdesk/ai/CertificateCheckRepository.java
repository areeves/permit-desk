package io.github.areeves.permitdesk.ai;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface CertificateCheckRepository extends JpaRepository<CertificateCheckJob, Long> {

    /** The current check. A unique index allows at most one that is not retired. */
    Optional<CertificateCheckJob> findByApplicationIdAndRetiredAtIsNull(long applicationId);

    /** Every check for the application, newest first. */
    List<CertificateCheckJob> findByApplicationIdOrderByIdDesc(long applicationId);

    Optional<CertificateCheckJob> findFirstByStatusAndRetiredAtIsNullOrderByIdAsc(
            CertificateCheckJob.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select job from CertificateCheckJob job where job.id = :id")
    Optional<CertificateCheckJob> findForUpdate(long id);
}
