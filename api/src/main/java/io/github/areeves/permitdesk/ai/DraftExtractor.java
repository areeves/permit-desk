package io.github.areeves.permitdesk.ai;

import java.time.ZoneId;
import java.time.ZoneOffset;

/** Turns a plain-language description of an event into suggested form values (AI-1). */
public interface DraftExtractor {

    /**
     * @param description untrusted text written by the applicant
     * @param zone the applicant's time zone, which decides what "tomorrow" means
     * @throws AiProviderException if the provider fails, times out or returns unusable output
     */
    AiResult<DraftSuggestion> extract(String description, ZoneId zone);

    default AiResult<DraftSuggestion> extract(String description) {
        return extract(description, ZoneOffset.UTC);
    }
}
