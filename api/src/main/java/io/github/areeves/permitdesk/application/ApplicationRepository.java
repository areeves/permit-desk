package io.github.areeves.permitdesk.application;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByOwnerIdOrderByUpdatedAtDesc(Long ownerId);

    List<Application> findByStatusOrderByEventStartAscIdAsc(ApplicationStatus status);

    List<Application> findByStatusIn(Collection<ApplicationStatus> statuses);

    Optional<Application> findByIdAndOwnerId(Long id, Long ownerId);

    /** Holds the row until the transaction ends, so decisions on one application take turns. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Application a where a.id = :id")
    Optional<Application> findForUpdate(Long id);
}
