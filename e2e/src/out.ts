/** Where results go. Compose mounts `e2e/out` here, so the CI job can read the summary. */
export const outDir = process.env.E2E_OUT_DIR ?? 'out';

/** The name of the attachment that carries a test's accessibility scans to the reporter. */
export const scansAttachment = 'accessibility-scans';
