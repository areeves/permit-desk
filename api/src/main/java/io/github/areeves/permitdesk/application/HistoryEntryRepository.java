package io.github.areeves.permitdesk.application;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface HistoryEntryRepository extends JpaRepository<HistoryEntry, Long> {

    List<HistoryEntry> findByApplicationIdOrderByOccurredAtAscIdAsc(Long applicationId);
}
