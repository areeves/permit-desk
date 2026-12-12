package io.github.areeves.permitdesk.application;

import static io.github.areeves.permitdesk.application.ApplicationStatus.APPROVED;
import static io.github.areeves.permitdesk.application.ApplicationStatus.CHANGES_REQUESTED;
import static io.github.areeves.permitdesk.application.ApplicationStatus.DRAFT;
import static io.github.areeves.permitdesk.application.ApplicationStatus.IN_REVIEW;
import static io.github.areeves.permitdesk.application.ApplicationStatus.ISSUED;
import static io.github.areeves.permitdesk.application.ApplicationStatus.REJECTED;
import static io.github.areeves.permitdesk.application.ApplicationStatus.SUBMITTED;
import static io.github.areeves.permitdesk.application.ApplicationStatus.WITHDRAWN;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ApplicationWorkflowTest {

    @ParameterizedTest
    @CsvSource({
        "DRAFT, SUBMITTED",
        "DRAFT, WITHDRAWN",
        "SUBMITTED, IN_REVIEW",
        "SUBMITTED, CHANGES_REQUESTED",
        "IN_REVIEW, APPROVED",
        "IN_REVIEW, REJECTED",
        "CHANGES_REQUESTED, SUBMITTED",
        "APPROVED, ISSUED"
    })
    void allowsTheTransitionsInTheDiagram(ApplicationStatus from, ApplicationStatus to) {
        assertThat(ApplicationWorkflow.canMove(from, to)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
        "DRAFT, APPROVED",
        "DRAFT, ISSUED",
        "SUBMITTED, DRAFT",
        "SUBMITTED, APPROVED",
        "REJECTED, SUBMITTED",
        "ISSUED, WITHDRAWN",
        "WITHDRAWN, SUBMITTED"
    })
    void rejectsEverythingElse(ApplicationStatus from, ApplicationStatus to) {
        assertThat(ApplicationWorkflow.canMove(from, to)).isFalse();
    }

    @Test
    void nothingLeavesAFinishedStatus() {
        for (ApplicationStatus finished : new ApplicationStatus[] {REJECTED, ISSUED, WITHDRAWN}) {
            assertThat(Arrays.stream(ApplicationStatus.values()))
                    .noneMatch(next -> ApplicationWorkflow.canMove(finished, next));
        }
    }

    @Test
    void onlyDraftsAndRequestedChangesCanBeEdited() {
        assertThat(DRAFT.isEditable()).isTrue();
        assertThat(CHANGES_REQUESTED.isEditable()).isTrue();
        assertThat(Arrays.stream(new ApplicationStatus[] {SUBMITTED, IN_REVIEW, APPROVED}))
                .noneMatch(ApplicationStatus::isEditable);
    }
}
