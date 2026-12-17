package io.github.areeves.permitdesk.ai;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface DraftSuggestionRepository extends JpaRepository<DraftSuggestionJob, Long> {

    Optional<DraftSuggestionJob> findByApplicationId(long applicationId);

    Optional<DraftSuggestionJob> findFirstByStatusOrderByIdAsc(DraftSuggestionJob.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select job from DraftSuggestionJob job where job.id = :id")
    Optional<DraftSuggestionJob> findForUpdate(long id);
}
