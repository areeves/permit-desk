package io.github.areeves.permitdesk.application;

import java.util.Map;

/** Lets another module hold back a submission until something is done. */
public interface SubmissionBlocker {

    /** Problems by error key; empty when nothing stands in the way. */
    Map<String, String> problems(long applicationId);
}
