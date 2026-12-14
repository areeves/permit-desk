package io.github.areeves.permitdesk.review;

import static io.github.areeves.permitdesk.TestSessions.signIn;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.completeForm;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.firstVenueId;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.submitComplete;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.areeves.permitdesk.TestDatabase;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(
        properties = {
            "app.demo-users.password=test-password",
            "app.storage.directory=target/test-uploads"
        })
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class ReviewerApiTest {

    private static final String BASE = "/api/v1/reviewer/applications";

    @Autowired private MockMvc mvc;

    private MockHttpSession applicant;
    private MockHttpSession coordinator;
    private MockHttpSession police;
    private MockHttpSession fire;
    private long venueId;

    @BeforeEach
    void signInAndFindAVenue() throws Exception {
        applicant = signIn(mvc, "applicant", "test-password");
        coordinator = signIn(mvc, "coordinator", "test-password");
        police = signIn(mvc, "police", "test-password");
        fire = signIn(mvc, "fire", "test-password");
        venueId = firstVenueId(mvc, applicant);
    }

    @Test
    void onlyReviewersMayUseTheReviewerEndpoints() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE).session(applicant)).andExpect(status().isForbidden());
        mvc.perform(get(BASE).session(coordinator)).andExpect(status().isForbidden());
    }

    @Test
    void aReviewerSeesOnlyWhatWasSentToTheirDepartment() throws Exception {
        long id = inReview("[\"POLICE\"]");

        assertThat(queueOf(police)).contains((int) id);
        assertThat(queueOf(fire)).doesNotContain((int) id);
        mvc.perform(get(BASE + "/" + id).session(fire)).andExpect(status().isNotFound());
        decide(fire, id, "APPROVE", null, 1).andExpect(status().isNotFound());
    }

    @Test
    void theDetailHasTheDocumentsAndHistory() throws Exception {
        long id = inReview("[\"POLICE\"]");

        String detail =
                mvc.perform(get(BASE + "/" + id).session(police))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.review.status").value("PENDING"))
                        .andExpect(
                                jsonPath(
                                        "$.history[*].action",
                                        contains("CREATED", "SUBMITTED", "ROUTED")))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        int attachmentId = JsonPath.read(detail, "$.documents[0].attachment.id");
        String file = BASE + "/" + id + "/attachments/" + attachmentId + "/content";
        mvc.perform(get(file).session(police)).andExpect(status().isOk());
        mvc.perform(get(file).session(fire)).andExpect(status().isNotFound());
    }

    @Test
    void theApplicationIsApprovedOnceEveryDepartmentApproves() throws Exception {
        long id = inReview("[\"POLICE\", \"FIRE\"]");

        decide(police, id, "APPROVE", null, 1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application.status").value("IN_REVIEW"));
        assertThat(queueOf(police)).doesNotContain((int) id);
        decide(police, id, "APPROVE", null, 1).andExpect(status().isConflict());

        decide(fire, id, "APPROVE", null, 1)
                .andExpect(jsonPath("$.application.status").value("APPROVED"));
    }

    @Test
    void oneRejectionRejectsTheApplication() throws Exception {
        long id = inReview("[\"POLICE\", \"FIRE\"]");

        decide(police, id, "REJECT", "Not safe.", 1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application.status").value("REJECTED"));
        decide(fire, id, "APPROVE", null, 1).andExpect(status().isConflict());
    }

    @Test
    void rejectingOrRequestingChangesNeedsAComment() throws Exception {
        long id = inReview("[\"POLICE\"]");

        decide(police, id, "REJECT", null, 1).andExpect(status().isBadRequest());
        decide(police, id, "REQUEST_CHANGES", "  ", 1).andExpect(status().isBadRequest());
    }

    @Test
    void aChangeRequestGoesBackToTheDepartmentThatAsked() throws Exception {
        long id = inReview("[\"POLICE\", \"FIRE\"]");
        decide(fire, id, "APPROVE", null, 1).andExpect(status().isOk());
        decide(police, id, "REQUEST_CHANGES", "Add a contact phone.", 1)
                .andExpect(jsonPath("$.application.status").value("CHANGES_REQUESTED"));
        mvc.perform(get("/api/v1/applications/" + id + "/history").session(applicant))
                .andExpect(
                        jsonPath(
                                "$[?(@.action=='CHANGES_REQUESTED')].comment",
                                contains("Add a contact phone.")));

        resubmit(id, "2027-06-01", "");

        assertThat(queueOf(police)).contains((int) id);
        assertThat(queueOf(fire)).doesNotContain((int) id);
        decide(police, id, "APPROVE", null, 1).andExpect(status().isConflict());
        decide(police, id, "APPROVE", null, 2)
                .andExpect(jsonPath("$.application.status").value("APPROVED"));
    }

    @Test
    void aNewDateUndoesEveryApproval() throws Exception {
        long id = inReview("[\"POLICE\", \"FIRE\"]");
        decide(fire, id, "APPROVE", null, 1).andExpect(status().isOk());
        decide(police, id, "REQUEST_CHANGES", "Pick another day.", 1).andExpect(status().isOk());

        resubmit(id, "2027-06-02", "");

        assertThat(queueOf(police)).contains((int) id);
        assertThat(queueOf(fire)).contains((int) id);
    }

    @Test
    void newRoutingAnswersBringInTheDepartmentsTheyCallFor() throws Exception {
        long id = inReview("[\"FIRE\"]");
        decide(fire, id, "REQUEST_CHANGES", "Say if there is alcohol.", 1)
                .andExpect(status().isOk());

        resubmit(id, "2027-06-01", "\"alcohol\": true,");

        assertThat(queueOf(police)).contains((int) id);
        assertThat(queueOf(fire)).contains((int) id);
    }

    private long inReview(String departmentsJson) throws Exception {
        long id =
                submitComplete(
                        mvc,
                        applicant,
                        venueId,
                        "Review " + System.nanoTime(),
                        "",
                        "2027-06-01");
        mvc.perform(
                        put("/api/v1/coordinator/applications/" + id + "/routing")
                                .session(coordinator)
                                .with(csrf())
                                .contentType(APPLICATION_JSON)
                                .content("{\"departments\": " + departmentsJson + "}"))
                .andExpect(status().isOk());
        return id;
    }

    private void resubmit(long id, String day, String extraFlags) throws Exception {
        String current =
                mvc.perform(get("/api/v1/applications/" + id).session(applicant))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        int version = JsonPath.read(current, "$.version");
        mvc.perform(
                        put("/api/v1/applications/" + id)
                                .session(applicant)
                                .with(csrf())
                                .contentType(APPLICATION_JSON)
                                .content(
                                        completeForm("Changed", venueId, version, extraFlags)
                                                .replace("2027-06-01", day)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/applications/" + id + "/submit").session(applicant).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_REVIEW"));
    }

    private ResultActions decide(
            MockHttpSession reviewer, long id, String decision, String comment, int revision)
            throws Exception {
        String text = comment == null ? "null" : "\"" + comment + "\"";
        return mvc.perform(
                post(BASE + "/" + id + "/decision")
                        .session(reviewer)
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(
                                "{\"decision\": \"%s\", \"comment\": %s, \"revision\": %d}"
                                        .formatted(decision, text, revision)));
    }

    private List<Integer> queueOf(MockHttpSession reviewer) throws Exception {
        String queue =
                mvc.perform(get(BASE).session(reviewer))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return JsonPath.read(queue, "$[*].id");
    }
}
