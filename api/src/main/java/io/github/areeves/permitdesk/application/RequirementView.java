package io.github.areeves.permitdesk.application;

/** One kind of document: whether this application needs it, and what has been uploaded. */
public record RequirementView(
        AttachmentKind kind,
        String label,
        boolean required,
        String reason,
        AttachmentView attachment) {}
