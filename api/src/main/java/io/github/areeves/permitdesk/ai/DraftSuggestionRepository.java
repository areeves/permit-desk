package io.github.areeves.permitdesk.ai;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface DraftSuggestionRepository extends JpaRepository<DraftSuggestionJob, Long> {

    /** The current request: the newest one for the application. */
    Optional<DraftSuggestionJob> findFirstByApplicationIdOrderByIdDesc(long applicationId);

    /** Every request for the application, newest first. */
    List<DraftSuggestionJob> findByApplicationIdOrderByIdDesc(long applicationId);

    Optional<DraftSuggestionJob> findFirstByStatusOrderByIdAsc(DraftSuggestionJob.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select job from DraftSuggestionJob job where job.id = :id")
    Optional<DraftSuggestionJob> findForUpdate(long id);
}
