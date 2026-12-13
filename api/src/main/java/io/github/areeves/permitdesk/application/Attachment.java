package io.github.areeves.permitdesk.application;

import io.github.areeves.permitdesk.identity.User;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** One uploaded document. An application has at most one of each kind. */
@Entity
@Table(name = "attachment")
class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private Application application;

    @Enumerated(EnumType.STRING)
    private AttachmentKind kind;

    private String originalFilename;
    private String contentType;
    private long sizeBytes;
    private String storageKey;
    private Instant uploadedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by")
    private User uploadedBy;

    protected Attachment() {}

    Attachment(Application application, AttachmentKind kind) {
        this.application = application;
        this.kind = kind;
    }

    /** Points this attachment at a newly stored file. */
    void store(
            String originalFilename,
            String contentType,
            long sizeBytes,
            String storageKey,
            Instant uploadedAt,
            User uploadedBy) {
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.storageKey = storageKey;
        this.uploadedAt = uploadedAt;
        this.uploadedBy = uploadedBy;
    }

    Long getId() {
        return id;
    }

    AttachmentKind getKind() {
        return kind;
    }

    String getOriginalFilename() {
        return originalFilename;
    }

    String getContentType() {
        return contentType;
    }

    long getSizeBytes() {
        return sizeBytes;
    }

    String getStorageKey() {
        return storageKey;
    }

    Instant getUploadedAt() {
        return uploadedAt;
    }
}
