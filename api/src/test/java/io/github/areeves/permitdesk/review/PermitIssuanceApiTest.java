package io.github.areeves.permitdesk.review;

import static io.github.areeves.permitdesk.TestSessions.signIn;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.createDraft;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.firstVenueId;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.submitComplete;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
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
class PermitIssuanceApiTest {

    private static final String BASE = "/api/v1/coordinator/applications";

    @Autowired private MockMvc mvc;

    private MockHttpSession applicant;
    private MockHttpSession coordinator;
    private MockHttpSession police;
    private long venueId;

    @BeforeEach
    void signInAndFindAVenue() throws Exception {
        applicant = signIn(mvc, "applicant", "test-password");
        coordinator = signIn(mvc, "coordinator", "test-password");
        police = signIn(mvc, "police", "test-password");
        venueId = firstVenueId(mvc, applicant);
    }

    @Test
    void onlyCoordinatorsMayIssueOrReadTheApprovedList() throws Exception {
        long id = approved("Staff only " + now(), "2029-01-05");

        mvc.perform(post(BASE + "/" + id + "/permit").with(csrf()))
                .andExpect(status().isUnauthorized());
        issue(applicant, id).andExpect(status().isForbidden());
        issue(police, id).andExpect(status().isForbidden());
        mvc.perform(get(BASE + "/approved").session(applicant)).andExpect(status().isForbidden());
        mvc.perform(get(BASE + "/approved").session(police)).andExpect(status().isForbidden());
    }

    @Test
    void issuingAnApprovedApplicationMakesItIssuedAndRecordsWho() throws Exception {
        long id = approved("Ready " + now(), "2029-01-10");

        issue(coordinator, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application.status").value("ISSUED"));

        mvc.perform(get("/api/v1/applications/" + id + "/history").session(applicant))
                .andExpect(
                        jsonPath("$[?(@.action=='PERMIT_ISSUED')].actorName")
                                .value("Demo Coordinator"))
                .andExpect(jsonPath("$[?(@.action=='PERMIT_ISSUED')].actorType").value("PERSON"))
                .andExpect(jsonPath("$[?(@.action=='PERMIT_ISSUED')].fromStatus").value("APPROVED"))
                .andExpect(jsonPath("$[?(@.action=='PERMIT_ISSUED')].toStatus").value("ISSUED"));
        assertThat(approvedIds()).doesNotContain((int) id);
    }

    @Test
    void theApprovedListHoldsApprovedApplicationsSoonestEventFirst() throws Exception {
        long later = approved("Later " + now(), "2029-02-20");
        long sooner = approved("Sooner " + now(), "2029-02-10");
        long inReview = submitComplete(mvc, applicant, venueId, "Open " + now(), "", "2029-02-15");
        route(inReview).andExpect(status().isOk());

        List<Integer> ids = approvedIds();

        assertThat(ids).contains((int) later, (int) sooner).doesNotContain((int) inReview);
        assertThat(ids.indexOf((int) sooner)).isLessThan(ids.indexOf((int) later));
    }

    @Test
    void onlyAnApprovedApplicationCanBeIssued() throws Exception {
        long submitted = submitComplete(mvc, applicant, venueId, "New " + now(), "", "2029-03-01");
        long inReview = submitComplete(mvc, applicant, venueId, "Open " + now(), "", "2029-03-02");
        route(inReview).andExpect(status().isOk());
        long issued = approved("Done " + now(), "2029-03-03");
        issue(coordinator, issued).andExpect(status().isOk());

        issue(coordinator, submitted).andExpect(status().isConflict());
        issue(coordinator, inReview).andExpect(status().isConflict());
        issue(coordinator, issued).andExpect(status().isConflict());

        mvc.perform(get(BASE + "/" + submitted).session(coordinator))
                .andExpect(jsonPath("$.application.status").value("SUBMITTED"));
    }

    @Test
    void draftsAndUnknownApplicationsLookLikeTheyDoNotExist() throws Exception {
        long draft = createDraft(mvc, applicant, "Draft " + now());

        issue(coordinator, draft).andExpect(status().isNotFound());
        issue(coordinator, 987654321L).andExpect(status().isNotFound());
    }

    @Test
    void aPermitAlreadyIssuedForTheSameVenueAndTimeStopsAnotherPermit() throws Exception {
        long first = approved("First " + now(), "2029-04-01");
        long second = approved("Second " + now(), "2029-04-01");
        issue(coordinator, first).andExpect(status().isOk());

        issue(coordinator, second)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("already issued")));

        mvc.perform(get(BASE + "/" + second).session(coordinator))
                .andExpect(jsonPath("$.application.status").value("APPROVED"))
                .andExpect(jsonPath("$.clashes[0].id").value((int) first))
                .andExpect(jsonPath("$.clashes[0].status").value("ISSUED"));
    }

    @Test
    void aClashWithAnApplicationThatIsOnlyApprovedIsJustAWarning() throws Exception {
        long first = approved("First " + now(), "2029-05-01");
        long second = approved("Second " + now(), "2029-05-01");

        issue(coordinator, second)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application.status").value("ISSUED"));

        // Once one is issued, the other is stopped.
        issue(coordinator, first).andExpect(status().isConflict());
    }

    @Test
    void aPermitOnAnotherDayDoesNotStopThisOne() throws Exception {
        long first = approved("Monday " + now(), "2029-06-04");
        long second = approved("Tuesday " + now(), "2029-06-05");
        issue(coordinator, first).andExpect(status().isOk());

        issue(coordinator, second).andExpect(status().isOk());
    }

    @Test
    void theCoordinatorCanReadTheHistoryOfAnyApplicationThatLeftDraft() throws Exception {
        long id = approved("Traceable " + now(), "2029-08-01");
        issue(coordinator, id).andExpect(status().isOk());

        mvc.perform(get(BASE + "/" + id + "/history").session(coordinator))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$[*].action")
                                .value(
                                        org.hamcrest.Matchers.contains(
                                                "CREATED",
                                                "SUBMITTED",
                                                "ROUTED",
                                                "REVIEW_APPROVED",
                                                "PERMIT_ISSUED")))
                .andExpect(
                        jsonPath("$[?(@.action=='ROUTED')].actorName").value("Demo Coordinator"));
    }

    @Test
    void historyForCoordinatorsIsForCoordinatorsOnlyAndNotForDrafts() throws Exception {
        long id = approved("Private " + now(), "2029-08-10");
        long draft = createDraft(mvc, applicant, "Draft " + now());

        mvc.perform(get(BASE + "/" + id + "/history")).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE + "/" + id + "/history").session(applicant))
                .andExpect(status().isForbidden());
        mvc.perform(get(BASE + "/" + draft + "/history").session(coordinator))
                .andExpect(status().isNotFound());
    }

    private long approved(String name, String day) throws Exception {
        long id = submitComplete(mvc, applicant, venueId, name, "", day);
        route(id).andExpect(status().isOk());
        mvc.perform(
                        post("/api/v1/reviewer/applications/" + id + "/decision")
                                .session(police)
                                .with(csrf())
                                .contentType(APPLICATION_JSON)
                                .content(
                                        "{\"decision\": \"APPROVE\", \"comment\": null, \"revision\": 1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application.status").value("APPROVED"));
        return id;
    }

    private ResultActions route(long id) throws Exception {
        return mvc.perform(
                put(BASE + "/" + id + "/routing")
                        .session(coordinator)
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"departments\": [\"POLICE\"]}"));
    }

    private ResultActions issue(MockHttpSession session, long id) throws Exception {
        return mvc.perform(post(BASE + "/" + id + "/permit").session(session).with(csrf()));
    }

    private List<Integer> approvedIds() throws Exception {
        String list =
                mvc.perform(get(BASE + "/approved").session(coordinator))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return JsonPath.read(list, "$[*].id");
    }

    private static long now() {
        return System.nanoTime();
    }
}
