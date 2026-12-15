package io.github.areeves.permitdesk.application;

import java.time.Instant;

public record AttachmentView(
        long id, String filename, String contentType, long sizeBytes, Instant uploadedAt) {

    static AttachmentView from(Attachment attachment) {
        return new AttachmentView(
                attachment.getId(),
                attachment.getOriginalFilename(),
                attachment.getContentType(),
                attachment.getSizeBytes(),
                attachment.getUploadedAt());
    }
}
