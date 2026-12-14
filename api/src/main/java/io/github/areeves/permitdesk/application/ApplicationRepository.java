package io.github.areeves.permitdesk.application;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByOwnerIdOrderByUpdatedAtDesc(Long ownerId);

    List<Application> findByStatusOrderByEventStartAscIdAsc(ApplicationStatus status);

    Optional<Application> findByIdAndOwnerId(Long id, Long ownerId);
}
