package io.github.areeves.permitdesk.ai;

/** Reads the values off an insurance certificate (AI-2). Comparing them is not its job. */
public interface CertificateExtractor {

    /**
     * @param certificateText untrusted text already extracted from the uploaded document
     * @throws AiProviderException if the provider fails, times out or returns unusable output
     */
    AiResult<CertificateDetails> extract(String certificateText);
}
