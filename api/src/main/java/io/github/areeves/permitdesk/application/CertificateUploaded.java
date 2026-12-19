package io.github.areeves.permitdesk.application;

/** A certificate of insurance was stored, replacing any earlier one. */
public record CertificateUploaded(long applicationId, String contentType) {}
