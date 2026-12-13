package io.github.areeves.permitdesk.application;

import java.util.Map;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** 422 with an {@code errors} map from field name to message. */
class ApplicationIncompleteException extends ErrorResponseException {

    ApplicationIncompleteException(Map<String, String> errors) {
        super(HttpStatusCode.valueOf(422), problem(errors), null);
    }

    private static ProblemDetail problem(Map<String, String> errors) {
        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(
                        HttpStatusCode.valueOf(422),
                        "The application is missing details or has details that need fixing.");
        problem.setProperty("errors", errors);
        return problem;
    }
}
