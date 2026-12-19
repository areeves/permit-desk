package io.github.areeves.permitdesk.ai;

import static io.github.areeves.permitdesk.TestSessions.signIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.areeves.permitdesk.TestDatabase;
import io.github.areeves.permitdesk.application.ApplicationFixtures;
import io.github.areeves.permitdesk.application.EventType;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// The scheduled run is pushed out of the way, so each test decides when the worker runs.
@SpringBootTest(
        properties = {
            "app.demo-users.password=test-password",
            "app.storage.directory=target/test-uploads",
            "app.ai.jobs.poll-delay=24h"
        })
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class DraftSuggestionApiTest {

    /** The newest request in the history, which comes first. */
    private static final String NEWEST = "$.draftSuggestions[0]";

    @Autowired private MockMvc mvc;
    @Autowired private DraftSuggestionWorker worker;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private DraftExtractor extractor;
    @MockitoBean private CertificateExtractor certificates;

    private MockHttpSession applicant;
    private long id;

    @BeforeEach
    void startADraft() throws Exception {
        // The scheduler may have run once at startup; nothing from another test may be waiting.
        jdbc.update("delete from draft_suggestion");
        applicant = signIn(mvc, "applicant", "test-password");
        id = ApplicationFixtures.createDraft(mvc, applicant, "My own name");
    }

    @Test
    void thereAreNoSuggestionsUntilTheyAreAskedFor() throws Exception {
        read().andExpect(jsonPath("$.status").value("NONE"));
    }

    @Test
    void aRequestIsPendingUntilTheWorkerRuns() throws Exception {
        ask("UTC")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"));
        modelSuggests();

        worker.runNext();

        read().andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.suggestion.eventName.value").value("River Run"))
                .andExpect(jsonPath("$.suggestion.eventDate.value").value("2030-06-12"));
    }

    @Test
    void onlyValuesThatWouldChangeTheFormNeedChecking() throws Exception {
        suggest();

        // Tents is suggested false and is already false. A date is never filled in.
        read().andExpect(jsonPath("$.unchecked.length()").value(2))
                .andExpect(jsonPath("$.unchecked[0]").value("eventName"))
                .andExpect(jsonPath("$.unchecked[1]").value("eventType"));
    }

    @Test
    void suggestionsDoNotChangeTheApplication() throws Exception {
        suggest();

        mvc.perform(get("/api/v1/applications/" + id).session(applicant))
                .andExpect(jsonPath("$.eventName").value("My own name"))
                .andExpect(jsonPath("$.eventType").doesNotExist());
    }

    @Test
    void submittingIsRefusedWhileSuggestionsAreUnchecked() throws Exception {
        makeComplete();
        suggest();

        submit().andExpect(status().is(422))
                .andExpect(
                        jsonPath("$.errors['suggestions.eventName']")
                                .value("Check the suggested event name."));
    }

    @Test
    void submittingWorksOnceEverySuggestionIsChecked() throws Exception {
        makeComplete();
        suggest();

        check("\"eventName\", \"eventType\", \"tents\"").andExpect(status().isOk());

        submit().andExpect(status().isOk());
    }

    @Test
    void aFailedRequestDoesNotBlockSubmitting() throws Exception {
        makeComplete();
        ask("UTC");
        when(extractor.extract(anyString(), any(ZoneId.class)))
                .thenThrow(new AiProviderException("down", null));

        worker.runNext();

        read().andExpect(jsonPath("$.status").value("FAILED"));
        submit().andExpect(status().isOk());
    }

    @Test
    void aSecondRequestWaitsForTheFirst() throws Exception {
        ask("UTC");

        ask("UTC").andExpect(status().isConflict());
    }

    @Test
    void newSuggestionsCannotReplaceUncheckedOnes() throws Exception {
        suggest();

        ask("UTC").andExpect(status().isConflict());
    }

    @Test
    void theApplicantsTimeZoneReachesTheModel() throws Exception {
        ask("America/New_York");
        modelSuggests();

        worker.runNext();

        verify(extractor).extract("A run by the river", ZoneId.of("America/New_York"));
    }

    @Test
    void anUnknownTimeZoneFallsBackToUtc() throws Exception {
        ask("Mars/Olympus");
        modelSuggests();

        worker.runNext();

        verify(extractor).extract("A run by the river", ZoneOffset.UTC);
    }

    @Test
    void theDescriptionIsKeptAfterTheJobFinishes() throws Exception {
        suggest();

        var description =
                jdbc.queryForObject(
                        "select description from draft_suggestion where application_id = ?",
                        String.class,
                        id);
        assertThat(description).isEqualTo("A run by the river");
    }

    @Test
    void anEarlierRequestIsKeptWhenANewOneFollows() throws Exception {
        makeComplete();
        suggest();
        check("\"eventName\", \"eventType\"").andExpect(status().isOk());
        suggest();
        check("\"eventName\", \"eventType\"").andExpect(status().isOk());
        submit().andExpect(status().isOk());

        var rows =
                jdbc.queryForObject(
                        "select count(*) from draft_suggestion where application_id = ?",
                        Integer.class,
                        id);
        assertThat(rows).isEqualTo(2);
        history().andExpect(jsonPath("$.draftSuggestions.length()").value(2));
    }

    @Test
    void anEarlierRequestCannotBeChecked() throws Exception {
        suggest();
        int earlierId = currentId();
        check("\"eventName\", \"eventType\"").andExpect(status().isOk());
        suggest();

        String body = "{\"id\": %d, \"fields\": [\"eventName\"]}".formatted(earlierId);

        postJson("/draft-suggestions/checked", body).andExpect(status().isConflict());
    }

    @Test
    void theHistoryKeepsWhatWasSuggestedAndWhatTheApplicantAccepted() throws Exception {
        makeComplete();
        suggest();
        check("\"eventName\", \"eventType\"").andExpect(status().isOk());
        submit().andExpect(status().isOk());

        // Accepted is what the application held at the check, not what was suggested. Tents matched
        // what was already saved, so it was never checked and is not there.
        history()
                .andExpect(jsonPath(NEWEST + ".description").value("A run by the river"))
                .andExpect(jsonPath(NEWEST + ".suggestion.eventName.value").value("River Run"))
                .andExpect(jsonPath(NEWEST + ".accepted.eventName").value("Complete"))
                .andExpect(jsonPath(NEWEST + ".accepted.tents").doesNotExist())
                .andExpect(jsonPath(NEWEST + ".unchecked.length()").value(0))
                .andExpect(jsonPath(NEWEST + ".call.promptVersion").value("test-v1"));
    }

    @Test
    void aDraftHasNoHistoryForCoordinatorsToSee() throws Exception {
        suggest();
        MockHttpSession coordinator = signIn(mvc, "coordinator", "test-password");

        mvc.perform(get(historyPath()).session(coordinator)).andExpect(status().isNotFound());
    }

    @Test
    void applicantsCannotReadTheHistory() throws Exception {
        mvc.perform(get(historyPath()).session(applicant)).andExpect(status().isForbidden());
    }

    @Test
    void anEmptyDescriptionIsABadRequest() throws Exception {
        postJson("/draft-suggestions", "{\"description\": \"  \"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void otherRolesCannotAskForSuggestions() throws Exception {
        MockHttpSession coordinator = signIn(mvc, "coordinator", "test-password");

        mvc.perform(get(path()).session(coordinator)).andExpect(status().isForbidden());
    }

    @Test
    void anApplicationThatDoesNotExistIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/applications/999999/draft-suggestions").session(applicant))
                .andExpect(status().isNotFound());
    }

    private void suggest() throws Exception {
        ask("UTC").andExpect(status().isAccepted());
        modelSuggests();
        worker.runNext();
    }

    private void modelSuggests() {
        var suggestion =
                new DraftSuggestion(
                        new Extracted<>("River Run", "River Run"),
                        new Extracted<>(EventType.RACE, "a run"),
                        null,
                        new Extracted<>(LocalDate.of(2030, 6, 12), "June 12"),
                        null,
                        null,
                        null,
                        null,
                        null,
                        new Extracted<>(false, "no tents"),
                        null);
        var call = new AiCall("test", "test-v1", Duration.ZERO, 0, 0);
        when(extractor.extract(anyString(), any(ZoneId.class)))
                .thenReturn(new AiResult<>(suggestion, call));
    }

    private void makeComplete() throws Exception {
        long venueId = ApplicationFixtures.firstVenueId(mvc, applicant);
        String form =
                ApplicationFixtures.completeForm(
                        "Complete", venueId, 0, "\"tents\": false, \"foodVendors\": false,");
        mvc.perform(
                        put("/api/v1/applications/" + id)
                                .session(applicant)
                                .with(csrf())
                                .contentType(APPLICATION_JSON)
                                .content(form))
                .andExpect(status().isOk());
        for (String kind : new String[] {"INSURANCE_CERTIFICATE", "SITE_PLAN", "ROUTE_MAP"}) {
            ApplicationFixtures.uploadPdf(mvc, applicant, id, kind);
        }
    }

    private String path() {
        return "/api/v1/applications/" + id + "/draft-suggestions";
    }

    private ResultActions read() throws Exception {
        return mvc.perform(get(path()).session(applicant)).andExpect(status().isOk());
    }

    private ResultActions ask(String zone) throws Exception {
        String body =
                """
                {"description": "A run by the river", "timeZone": "%s"}
                """
                        .formatted(zone);
        return postJson("/draft-suggestions", body);
    }

    private int currentId() throws Exception {
        String current = read().andReturn().getResponse().getContentAsString();
        return JsonPath.read(current, "$.id");
    }

    private ResultActions check(String fields) throws Exception {
        String body = "{\"id\": %d, \"fields\": [%s]}".formatted(currentId(), fields);
        return postJson("/draft-suggestions/checked", body);
    }

    private String historyPath() {
        return "/api/v1/coordinator/applications/" + id + "/ai-history";
    }

    /** A coordinator reads the history. Coordinators only see applications that were submitted. */
    private ResultActions history() throws Exception {
        MockHttpSession coordinator = signIn(mvc, "coordinator", "test-password");
        return mvc.perform(get(historyPath()).session(coordinator)).andExpect(status().isOk());
    }

    private ResultActions submit() throws Exception {
        return postJson("/submit", "");
    }

    private ResultActions postJson(String suffix, String body) throws Exception {
        var request =
                post("/api/v1/applications/" + id + suffix)
                        .session(applicant)
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(body);
        return mvc.perform(request);
    }
}
