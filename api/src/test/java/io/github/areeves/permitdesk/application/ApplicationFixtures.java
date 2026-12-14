package io.github.areeves.permitdesk.application;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

/** Shared steps for integration tests of applications. */
final class ApplicationFixtures {

    static final byte[] PDF = "%PDF-1.4\nnot a real document\n".getBytes();

    private ApplicationFixtures() {}

    static long firstVenueId(MockMvc mvc, MockHttpSession session) throws Exception {
        String venues =
                mvc.perform(get("/api/v1/venues").session(session))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return ((Number) JsonPath.read(venues, "$[0].id")).longValue();
    }

    static long createDraft(MockMvc mvc, MockHttpSession session, String eventName)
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

    static String completeForm(String eventName, long venueId, long version, String extra) {
        return """
        {"eventName": "%s", "eventType": "STREET_FAIR", "venueId": %d,
         "organizerName": "Pat Organizer", "organizerEmail": "pat@example.com",
         "setupStart": "2027-06-01T08:00:00Z", "eventStart": "2027-06-01T10:00:00Z",
         "eventEnd": "2027-06-01T16:00:00Z", "teardownEnd": "2027-06-01T18:00:00Z",
         "expectedAttendance": 300, %s "version": %d}
        """
                .formatted(eventName, venueId, extra, version);
    }

    static void uploadPdf(MockMvc mvc, MockHttpSession session, long id, String kind)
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
