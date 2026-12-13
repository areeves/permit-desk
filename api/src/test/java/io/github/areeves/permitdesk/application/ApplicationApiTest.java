package io.github.areeves.permitdesk.application;

import static io.github.areeves.permitdesk.TestSessions.signIn;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.areeves.permitdesk.TestDatabase;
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
class ApplicationApiTest {

    private static final String PASSWORD = "test-password";

    @Autowired private MockMvc mvc;

    private MockHttpSession applicant;
    private long venueId;

    @BeforeEach
    void signInAndFindAVenue() throws Exception {
        applicant = signIn(mvc, "applicant", PASSWORD);
        String venues =
                mvc.perform(get("/api/v1/venues").session(applicant))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        venueId = ((Number) JsonPath.read(venues, "$[0].id")).longValue();
    }

    @Test
    void anAnonymousUserIsTurnedAway() throws Exception {
        mvc.perform(get("/api/v1/applications")).andExpect(status().isUnauthorized());
    }

    @Test
    void otherRolesCannotUseTheApplicantEndpoints() throws Exception {
        MockHttpSession coordinator = signIn(mvc, "coordinator", PASSWORD);

        mvc.perform(get("/api/v1/applications").session(coordinator))
                .andExpect(status().isForbidden());
    }

    @Test
    void anApplicantCreatesADraftAndSeesItInTheList() throws Exception {
        long id = createDraft("List me " + System.nanoTime());

        mvc.perform(get("/api/v1/applications").session(applicant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + id + ")].status").value("DRAFT"));
    }

    @Test
    void aNewDraftGetsACreatedHistoryEntry() throws Exception {
        long id = createDraft("History " + System.nanoTime());

        mvc.perform(get("/api/v1/applications/" + id + "/history").session(applicant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].action").value("CREATED"))
                .andExpect(jsonPath("$[0].actorType").value("PERSON"))
                .andExpect(jsonPath("$[0].actorName").value("Demo Applicant"))
                .andExpect(jsonPath("$[0].toStatus").value("DRAFT"));
    }

    @Test
    void savingADraftKeepsPartialDetailsAndBumpsTheVersion() throws Exception {
        long id = createDraft("Partial");

        mvc.perform(
                        put("/api/v1/applications/" + id)
                                .session(applicant)
                                .with(csrf())
                                .contentType(APPLICATION_JSON)
                                .content(
                                        """
                                        {"eventName": "  Renamed  ", "organizerPhone": "",
                                         "tents": true, "version": 0}
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventName").value("Renamed"))
                .andExpect(jsonPath("$.organizerPhone").doesNotExist())
                .andExpect(jsonPath("$.tents").value(true))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void savingWithAStaleVersionIsAConflict() throws Exception {
        long id = createDraft("Stale");

        mvc.perform(
                        put("/api/v1/applications/" + id)
                                .session(applicant)
                                .with(csrf())
                                .contentType(APPLICATION_JSON)
                                .content("{\"eventName\": \"Late\", \"version\": 41}"))
                .andExpect(status().isConflict());
    }

    @Test
    void anUnknownVenueIsABadRequest() throws Exception {
        mvc.perform(
                        post("/api/v1/applications")
                                .session(applicant)
                                .with(csrf())
                                .contentType(APPLICATION_JSON)
                                .content("{\"venueId\": 999999}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void submittingAnIncompleteDraftListsWhatIsMissing() throws Exception {
        long id = createDraft("Incomplete");

        mvc.perform(post("/api/v1/applications/" + id + "/submit").session(applicant).with(csrf()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errors.venueId").exists())
                .andExpect(jsonPath("$.errors.organizerName").exists())
                .andExpect(jsonPath("$.errors.eventName").doesNotExist());
    }

    @Test
    void submittingACompleteDraftLocksItAndRecordsHistory() throws Exception {
        long id = createDraft("Complete");
        save(id, completeForm("Complete", 0)).andExpect(status().isOk());
        ApplicationFixtures.uploadPdf(mvc, applicant, id, "INSURANCE_CERTIFICATE");
        // The form has food vendors, which also needs a site plan.
        ApplicationFixtures.uploadPdf(mvc, applicant, id, "SITE_PLAN");

        mvc.perform(post("/api/v1/applications/" + id + "/submit").session(applicant).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.editable").value(false))
                .andExpect(jsonPath("$.withdrawable").value(true));

        save(id, completeForm("Changed", 2)).andExpect(status().isConflict());

        mvc.perform(get("/api/v1/applications/" + id + "/history").session(applicant))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].action").value("SUBMITTED"))
                .andExpect(jsonPath("$[1].fromStatus").value("DRAFT"))
                .andExpect(jsonPath("$[1].toStatus").value("SUBMITTED"));
    }

    @Test
    void aDraftCanBeWithdrawnButNotTwice() throws Exception {
        long id = createDraft("Withdraw");

        mvc.perform(
                        post("/api/v1/applications/" + id + "/withdraw")
                                .session(applicant)
                                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WITHDRAWN"))
                .andExpect(jsonPath("$.withdrawable").value(false));

        mvc.perform(
                        post("/api/v1/applications/" + id + "/withdraw")
                                .session(applicant)
                                .with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void anotherApplicantCannotSeeOrChangeIt() throws Exception {
        String name = "Private " + System.nanoTime();
        long id = createDraft(name);
        MockHttpSession other = signIn(mvc, "applicant2", PASSWORD);

        mvc.perform(get("/api/v1/applications").session(other))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].eventName", not(hasItem(name))));
        mvc.perform(get("/api/v1/applications/" + id).session(other))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/applications/" + id + "/withdraw").session(other).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/applications/" + id + "/history").session(other))
                .andExpect(status().isNotFound());
    }

    private long createDraft(String eventName) throws Exception {
        String body =
                mvc.perform(
                                post("/api/v1/applications")
                                        .session(applicant)
                                        .with(csrf())
                                        .contentType(APPLICATION_JSON)
                                        .content("{\"eventName\": \"" + eventName + "\"}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions save(long id, String json) throws Exception {
        return mvc.perform(
                put("/api/v1/applications/" + id)
                        .session(applicant)
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(json));
    }

    private String completeForm(String eventName, long version) {
        return """
        {"eventName": "%s", "eventType": "STREET_FAIR", "venueId": %d,
         "organizerName": "Pat Organizer", "organizerEmail": "pat@example.com",
         "setupStart": "2027-06-01T08:00:00Z", "eventStart": "2027-06-01T10:00:00Z",
         "eventEnd": "2027-06-01T16:00:00Z", "teardownEnd": "2027-06-01T18:00:00Z",
         "expectedAttendance": 300, "foodVendors": true, "version": %d}
        """
                .formatted(eventName, venueId, version);
    }
}
