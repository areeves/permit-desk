package io.github.areeves.permitdesk.application;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface AttachmentRepository extends JpaRepository<Attachment, Long> {

    List<Attachment> findByApplicationId(Long applicationId);

    Optional<Attachment> findByApplicationIdAndKind(Long applicationId, AttachmentKind kind);

    Optional<Attachment> findByIdAndApplicationId(Long id, Long applicationId);
}
