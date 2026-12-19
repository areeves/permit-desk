package io.github.areeves.permitdesk.ai;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface CertificateCheckRepository extends JpaRepository<CertificateCheckJob, Long> {

    Optional<CertificateCheckJob> findByApplicationId(long applicationId);

    Optional<CertificateCheckJob> findFirstByStatusOrderByIdAsc(CertificateCheckJob.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select job from CertificateCheckJob job where job.id = :id")
    Optional<CertificateCheckJob> findForUpdate(long id);
}
