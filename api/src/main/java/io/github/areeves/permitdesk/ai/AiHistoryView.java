package io.github.areeves.permitdesk.ai;

import java.util.List;

/** Every AI request kept for one application, newest first in each list. */
record AiHistoryView(
        List<DraftRequestRecord> draftSuggestions,
        List<CertificateCheckRecord> certificateChecks) {}
