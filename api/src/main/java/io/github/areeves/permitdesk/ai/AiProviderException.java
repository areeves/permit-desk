package io.github.areeves.permitdesk.ai;

/** A provider failed, timed out or returned output that did not validate. */
public class AiProviderException extends RuntimeException {

    public AiProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
