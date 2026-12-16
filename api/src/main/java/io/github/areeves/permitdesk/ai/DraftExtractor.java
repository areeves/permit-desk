package io.github.areeves.permitdesk.ai;

/** Turns a plain-language description of an event into suggested form values (AI-1). */
public interface DraftExtractor {

    /**
     * @param description untrusted text written by the applicant
     * @throws AiProviderException if the provider fails, times out or returns unusable output
     */
    AiResult<DraftSuggestion> extract(String description);
}
