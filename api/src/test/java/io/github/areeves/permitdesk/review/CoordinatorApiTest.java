package io.github.areeves.permitdesk.review;

import static io.github.areeves.permitdesk.TestSessions.signIn;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.createDraft;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.firstVenueId;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.submitComplete;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.venueIdNamed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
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
class CoordinatorApiTest {

    private static final String BASE = "/api/v1/coordinator/applications";

    @Autowired private MockMvc mvc;

    private MockHttpSession applicant;
    private MockHttpSession coordinator;
    private long venueId;

    @BeforeEach
    void signInAndFindAVenue() throws Exception {
        applicant = signIn(mvc, "applicant", "test-password");
        coordinator = signIn(mvc, "coordinator", "test-password");
        venueId = firstVenueId(mvc, applicant);
    }

    @Test
    void onlyCoordinatorsMayUseTheCoordinatorEndpoints() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE).session(applicant)).andExpect(status().isForbidden());
        mvc.perform(get(BASE).session(signIn(mvc, "fire", "test-password")))
                .andExpect(status().isForbidden());
    }

    @Test
    void theQueueListsSubmittedApplicationsSoonestEventFirst() throws Exception {
        long later = submitComplete(mvc, applicant, venueId, "Later " + now(), "", "2027-06-01");
        long sooner = submitComplete(mvc, applicant, venueId, "Sooner " + now(), "", "2027-03-01");

        String queue =
                mvc.perform(get(BASE).session(coordinator))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        List<Integer> ids = JsonPath.read(queue, "$[*].id");
        assertThat(ids).contains((int) later, (int) sooner);
        assertThat(ids.indexOf((int) sooner)).isLessThan(ids.indexOf((int) later));
    }

    @Test
    void draftsAndWithdrawnApplicationsAreNotInTheQueue() throws Exception {
        long draft = createDraft(mvc, applicant, "Just a draft " + now());
        long withdrawn =
                submitComplete(mvc, applicant, venueId, "Pulled " + now(), "", "2027-06-01");
        mvc.perform(
                        post("/api/v1/applications/" + withdrawn + "/withdraw")
                                .session(applicant)
                                .with(csrf()))
                .andExpect(status().isOk());

        String queue =
                mvc.perform(get(BASE).session(coordinator))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        List<Integer> ids = JsonPath.read(queue, "$[*].id");
        assertThat(ids).doesNotContain((int) draft, (int) withdrawn);
        mvc.perform(get(BASE + "/" + draft).session(coordinator)).andExpect(status().isNotFound());
    }

    @Test
    void theDetailSuggestsDepartmentsAndSaysWhy() throws Exception {
        long street = venueIdNamed(mvc, applicant, "Demoux Promenade");
        long id =
                submitComplete(
                        mvc,
                        applicant,
                        street,
                        "Parade " + now(),
                        "\"roadClosure\": true, \"alcohol\": true,",
                        "2027-06-01");

        mvc.perform(get(BASE + "/" + id).session(coordinator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.suggestions[*].code", contains("POLICE", "TRANSPORTATION")))
                .andExpect(
                        jsonPath(
                                "$.suggestions[?(@.code=='POLICE')].reasons[*]",
                                contains("Closes a road", "Serves alcohol")))
                .andExpect(jsonPath("$.departments", hasSize(5)))
                .andExpect(jsonPath("$.reviews", hasSize(0)));
    }

    @Test
    void aParkVenueSuggestsParks() throws Exception {
        long park = venueIdNamed(mvc, applicant, "Field of Rebirth");
        long id = submitComplete(mvc, applicant, park, "Picnic " + now(), "", "2027-06-01");

        mvc.perform(get(BASE + "/" + id).session(coordinator))
                .andExpect(jsonPath("$.suggestions[*].code", contains("PARKS")));
    }

    @Test
    void confirmingRoutingStartsTheReviewAndLeavesTheQueue() throws Exception {
        long id =
                submitComplete(
                        mvc,
                        applicant,
                        venueId,
                        "Routed " + now(),
                        "\"roadClosure\": true,",
                        "2027-06-01");

        route(id, "[\"POLICE\", \"TRANSPORTATION\"]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application.status").value("IN_REVIEW"))
                .andExpect(jsonPath("$.reviews", hasSize(2)))
                .andExpect(jsonPath("$.reviews[0].status").value("PENDING"));

        String queue =
                mvc.perform(get(BASE).session(coordinator))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        List<Integer> ids = JsonPath.read(queue, "$[*].id");
        assertThat(ids).doesNotContain((int) id);

        mvc.perform(get("/api/v1/applications/" + id + "/history").session(applicant))
                .andExpect(jsonPath("$[?(@.action=='ROUTED')].actorName").value("Demo Coordinator"))
                .andExpect(jsonPath("$[?(@.action=='ROUTED')].actorType").value("PERSON"))
                .andExpect(jsonPath("$[?(@.action=='ROUTED')].toStatus").value("IN_REVIEW"));
    }

    @Test
    void theCoordinatorMayChooseDifferentDepartmentsThanSuggested() throws Exception {
        long id = submitComplete(mvc, applicant, venueId, "Own choice " + now(), "", "2027-06-01");

        route(id, "[\"HEALTH\"]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviews[*].code", contains("HEALTH")));
    }

    @Test
    void routingNeedsKnownDepartmentsAndAtLeastOne() throws Exception {
        long id = submitComplete(mvc, applicant, venueId, "Bad routing " + now(), "", "2027-06-01");

        route(id, "[]").andExpect(status().isBadRequest());
        route(id, "[\"NAVY\"]").andExpect(status().isBadRequest());

        mvc.perform(get(BASE + "/" + id).session(coordinator))
                .andExpect(jsonPath("$.application.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.reviews", hasSize(0)));
    }

    @Test
    void anApplicationCanOnlyBeRoutedOnce() throws Exception {
        long id = submitComplete(mvc, applicant, venueId, "Twice " + now(), "", "2027-06-01");
        route(id, "[\"FIRE\"]").andExpect(status().isOk());

        route(id, "[\"POLICE\"]").andExpect(status().isConflict());

        mvc.perform(get(BASE + "/" + id).session(coordinator))
                .andExpect(jsonPath("$.reviews", hasSize(1)));
    }

    @Test
    void overlappingApplicationsAtTheSameVenueClashAndAreListed() throws Exception {
        long other = submitComplete(mvc, applicant, venueId, "First " + now(), "", "2028-03-01");
        long id = submitComplete(mvc, applicant, venueId, "Second " + now(), "", "2028-03-01");

        mvc.perform(get(BASE + "/" + id).session(coordinator))
                .andExpect(jsonPath("$.clashes", hasSize(1)))
                .andExpect(jsonPath("$.clashes[0].id").value((int) other))
                .andExpect(jsonPath("$.clashes[0].status").value("SUBMITTED"))
                .andExpect(jsonPath("$.clashes[0].setupStart").value("2028-03-01T08:00:00Z"));
        mvc.perform(get(BASE + "/" + other).session(coordinator))
                .andExpect(jsonPath("$.clashes[0].id").value((int) id));

        String queue =
                mvc.perform(get(BASE).session(coordinator))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        List<Integer> clashes =
                JsonPath.read(queue, "$[?(@.id==" + id + " || @.id==" + other + ")].clashes");
        assertThat(clashes).containsExactly(1, 1);
    }

    @Test
    void differentVenuesOrDaysDoNotClash() throws Exception {
        long park = venueIdNamed(mvc, applicant, "Dampmere Park");
        long market = venueIdNamed(mvc, applicant, "Demoux Promenade");
        submitComplete(mvc, applicant, park, "Park " + now(), "", "2028-04-01");
        submitComplete(mvc, applicant, market, "Street " + now(), "", "2028-04-02");
        long id = submitComplete(mvc, applicant, market, "Other " + now(), "", "2028-04-03");

        mvc.perform(get(BASE + "/" + id).session(coordinator))
                .andExpect(jsonPath("$.clashes", hasSize(0)));
    }

    @Test
    void withdrawnApplicationsDoNotClashButRoutedOnesDo() throws Exception {
        long pulled = submitComplete(mvc, applicant, venueId, "Pulled " + now(), "", "2028-05-01");
        mvc.perform(
                        post("/api/v1/applications/" + pulled + "/withdraw")
                                .session(applicant)
                                .with(csrf()))
                .andExpect(status().isOk());
        long routed = submitComplete(mvc, applicant, venueId, "Routed " + now(), "", "2028-05-01");
        route(routed, "[\"FIRE\"]").andExpect(status().isOk());
        long id = submitComplete(mvc, applicant, venueId, "Newest " + now(), "", "2028-05-01");

        mvc.perform(get(BASE + "/" + id).session(coordinator))
                .andExpect(jsonPath("$.clashes", hasSize(1)))
                .andExpect(jsonPath("$.clashes[0].id").value((int) routed))
                .andExpect(jsonPath("$.clashes[0].status").value("IN_REVIEW"));
    }

    private ResultActions route(long id, String departmentsJson) throws Exception {
        return mvc.perform(
                put(BASE + "/" + id + "/routing")
                        .session(coordinator)
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"departments\": " + departmentsJson + "}"));
    }

    private static long now() {
        return System.nanoTime();
    }
}
