package io.github.areeves.permitdesk.venue;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface VenueRepository extends JpaRepository<Venue, Long> {

    /** Holds the row until the transaction ends, so work on one venue takes turns. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venue v where v.id = :id")
    Optional<Venue> findForUpdate(Long id);
}
