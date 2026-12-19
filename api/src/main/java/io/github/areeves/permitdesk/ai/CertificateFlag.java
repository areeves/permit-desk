package io.github.areeves.permitdesk.ai;

/**
 * One thing a person should look at on a certificate. The text may repeat words from the document,
 * so it is shown as text and never as markup.
 *
 * @param code stable name of the problem, for tests and the web app
 */
record CertificateFlag(String code, String message) {}
