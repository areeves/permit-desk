package io.github.areeves.permitdesk.application;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

/** Shared steps for integration tests of applications. */
public final class ApplicationFixtures {

    public static final byte[] PDF = "%PDF-1.4\nnot a real document\n".getBytes();

    private ApplicationFixtures() {}

    public static long firstVenueId(MockMvc mvc, MockHttpSession session) throws Exception {
        String venues =
                mvc.perform(get("/api/v1/venues").session(session))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return ((Number) JsonPath.read(venues, "$[0].id")).longValue();
    }

    public static long venueIdNamed(MockMvc mvc, MockHttpSession session, String name)
            throws Exception {
        String venues =
                mvc.perform(get("/api/v1/venues").session(session))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        java.util.List<Integer> ids = JsonPath.read(venues, "$[?(@.name=='" + name + "')].id");
        return ids.get(0);
    }

    /**
     * Creates, completes (with every document) and submits an application. {@code day} replaces the
     * default date, so tests can control the order of events.
     */
    public static long submitComplete(
            MockMvc mvc,
            MockHttpSession session,
            long venueId,
            String eventName,
            String extraFlags,
            String day)
            throws Exception {
        long id = createDraft(mvc, session, eventName);
        mvc.perform(
                        put("/api/v1/applications/" + id)
                                .session(session)
                                .with(csrf())
                                .contentType(APPLICATION_JSON)
                                .content(
                                        completeForm(eventName, venueId, 0, extraFlags)
                                                .replace("2027-06-01", day)))
                .andExpect(status().isOk());
        for (AttachmentKind kind : AttachmentKind.values()) {
            uploadPdf(mvc, session, id, kind.name());
        }
        mvc.perform(post("/api/v1/applications/" + id + "/submit").session(session).with(csrf()))
                .andExpect(status().isOk());
        return id;
    }

    public static long createDraft(MockMvc mvc, MockHttpSession session, String eventName)
            throws Exception {
        String body =
                mvc.perform(
                                post("/api/v1/applications")
                                        .session(session)
                                        .with(csrf())
                                        .contentType(APPLICATION_JSON)
                                        .content("{\"eventName\": \"" + eventName + "\"}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    public static String completeForm(String eventName, long venueId, long version, String extra) {
        return """
        {"eventName": "%s", "eventType": "STREET_FAIR", "venueId": %d,
         "organizerName": "Pat Organizer", "organizerEmail": "pat@example.com",
         "setupStart": "2027-06-01T08:00:00Z", "eventStart": "2027-06-01T10:00:00Z",
         "eventEnd": "2027-06-01T16:00:00Z", "teardownEnd": "2027-06-01T18:00:00Z",
         "expectedAttendance": 300, %s "version": %d}
        """
                .formatted(eventName, venueId, extra, version);
    }

    public static void uploadPdf(MockMvc mvc, MockHttpSession session, long id, String kind)
            throws Exception {
        mvc.perform(
                        multipart("/api/v1/applications/" + id + "/attachments")
                                .file(
                                        new MockMultipartFile(
                                                "file", "doc.pdf", "application/pdf", PDF))
                                .param("kind", kind)
                                .session(session)
                                .with(csrf()))
                .andExpect(status().isCreated());
    }
}
