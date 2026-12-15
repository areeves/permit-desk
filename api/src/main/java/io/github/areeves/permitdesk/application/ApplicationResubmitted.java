package io.github.areeves.permitdesk.application;

/**
 * Published, inside the same transaction, when an applicant sends an application back to review.
 */
public record ApplicationResubmitted(ApplicationView application) {}
