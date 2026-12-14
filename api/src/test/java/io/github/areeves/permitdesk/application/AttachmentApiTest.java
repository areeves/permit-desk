package io.github.areeves.permitdesk.application;

import static io.github.areeves.permitdesk.TestSessions.signIn;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.PDF;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.completeForm;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.createDraft;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.firstVenueId;
import static io.github.areeves.permitdesk.application.ApplicationFixtures.uploadPdf;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

@SpringBootTest(
        properties = {
            "app.demo-users.password=test-password",
            "app.storage.directory=target/test-uploads"
        })
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class AttachmentApiTest {

    private static final byte[] PNG = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0
    };

    @Autowired private MockMvc mvc;

    private MockHttpSession applicant;
    private long venueId;

    @BeforeEach
    void signInAndFindAVenue() throws Exception {
        applicant = signIn(mvc, "applicant", "test-password");
        venueId = firstVenueId(mvc, applicant);
    }

    @Test
    void aNewDraftOnlyNeedsInsurance() throws Exception {
        long id = createDraft(mvc, applicant, "Needs");

        mvc.perform(get(attachments(id)).session(applicant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.kind=='INSURANCE_CERTIFICATE')].required").value(true))
                .andExpect(jsonPath("$[?(@.kind=='SITE_PLAN')].required").value(false))
                .andExpect(jsonPath("$[?(@.kind=='ROUTE_MAP')].required").value(false))
                .andExpect(
                        jsonPath("$[?(@.kind=='INSURANCE_CERTIFICATE')].label")
                                .value("Certificate of insurance"));
    }

    @Test
    void savedDetailsDecideWhichDocumentsAreNeeded() throws Exception {
        long id = createDraft(mvc, applicant, "Details");
        save(id, completeForm("Details", venueId, 0, "\"tents\": true, \"roadClosure\": true,"))
                .andExpect(status().isOk());

        mvc.perform(get(attachments(id)).session(applicant))
                .andExpect(jsonPath("$[?(@.kind=='SITE_PLAN')].required").value(true))
                .andExpect(
                        jsonPath("$[?(@.kind=='SITE_PLAN')].reason")
                                .value("Needed because the event has tents."))
                .andExpect(jsonPath("$[?(@.kind=='ROUTE_MAP')].required").value(true))
                .andExpect(
                        jsonPath("$[?(@.kind=='ROUTE_MAP')].reason")
                                .value("Needed because the event closes a road."));
    }

    @Test
    void uploadingAPdfShowsItInTheList() throws Exception {
        long id = createDraft(mvc, applicant, "Upload");

        mvc.perform(upload(id, "INSURANCE_CERTIFICATE", "cert.pdf", PDF))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filename").value("cert.pdf"))
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.sizeBytes").value(PDF.length));

        mvc.perform(get(attachments(id)).session(applicant))
                .andExpect(
                        jsonPath("$[?(@.kind=='INSURANCE_CERTIFICATE')].attachment.filename")
                                .value("cert.pdf"));
    }

    @Test
    void theRealTypeIsCheckedNotTheNameOrDeclaredType() throws Exception {
        long id = createDraft(mvc, applicant, "Types");

        mvc.perform(upload(id, "SITE_PLAN", "plan.pdf", "just some text".getBytes()))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(upload(id, "SITE_PLAN", "plan.png", PNG))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("image/png"));
    }

    @Test
    void emptyAndOversizedFilesAreRefused() throws Exception {
        long id = createDraft(mvc, applicant, "Sizes");
        byte[] tooBig = new byte[(int) AttachmentService.MAX_BYTES + 1];
        System.arraycopy(PDF, 0, tooBig, 0, PDF.length);

        mvc.perform(upload(id, "ROUTE_MAP", "empty.pdf", new byte[0]))
                .andExpect(status().isBadRequest());
        mvc.perform(upload(id, "ROUTE_MAP", "big.pdf", tooBig)).andExpect(status().is(413));
    }

    @Test
    void uploadingAgainReplacesTheFile() throws Exception {
        long id = createDraft(mvc, applicant, "Replace");
        mvc.perform(upload(id, "INSURANCE_CERTIFICATE", "old.pdf", PDF))
                .andExpect(status().isCreated());
        mvc.perform(upload(id, "INSURANCE_CERTIFICATE", "new.png", PNG))
                .andExpect(status().isCreated());

        mvc.perform(get(attachments(id)).session(applicant))
                .andExpect(
                        jsonPath("$[?(@.kind=='INSURANCE_CERTIFICATE')].attachment.filename")
                                .value("new.png"));
    }

    @Test
    void aStoredFileCanBeDownloadedUnderASafeName() throws Exception {
        long id = createDraft(mvc, applicant, "Download");
        String body =
                mvc.perform(upload(id, "INSURANCE_CERTIFICATE", "..\\..\\evil/cert.pdf", PDF))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.filename").value("cert.pdf"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        long attachmentId = ((Number) JsonPath.read(body, "$.id")).longValue();

        mvc.perform(get(attachments(id) + "/" + attachmentId + "/content").session(applicant))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", startsWith("attachment")))
                .andExpect(content().bytes(PDF));
    }

    @Test
    void aMissingDocumentBlocksSubmittingUntilItIsUploaded() throws Exception {
        long id = createDraft(mvc, applicant, "Blocked");
        save(id, completeForm("Blocked", venueId, 0, "\"roadClosure\": true,"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/applications/" + id + "/submit").session(applicant).with(csrf()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(
                        jsonPath("$.errors['attachments.INSURANCE_CERTIFICATE']")
                                .value("Upload the certificate of insurance."))
                .andExpect(
                        jsonPath("$.errors['attachments.ROUTE_MAP']")
                                .value("Upload the route map."))
                .andExpect(jsonPath("$.errors.eventName").doesNotExist());

        uploadPdf(mvc, applicant, id, "INSURANCE_CERTIFICATE");
        uploadPdf(mvc, applicant, id, "ROUTE_MAP");

        mvc.perform(post("/api/v1/applications/" + id + "/submit").session(applicant).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    void aDocumentCanBeRemovedWhileEditing() throws Exception {
        long id = createDraft(mvc, applicant, "Remove");
        uploadPdf(mvc, applicant, id, "INSURANCE_CERTIFICATE");
        String listed =
                mvc.perform(get(attachments(id)).session(applicant))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        List<Integer> ids =
                JsonPath.read(listed, "$[?(@.kind=='INSURANCE_CERTIFICATE')].attachment.id");
        long attachmentId = ids.get(0);

        mvc.perform(delete(attachments(id) + "/" + attachmentId).session(applicant).with(csrf()))
                .andExpect(status().isNoContent());

        mvc.perform(get(attachments(id)).session(applicant))
                .andExpect(
                        jsonPath("$[?(@.kind=='INSURANCE_CERTIFICATE' && @.attachment == null)]")
                                .isNotEmpty());
    }

    @Test
    void documentsAreLockedOnceSubmitted() throws Exception {
        long id = createDraft(mvc, applicant, "Locked");
        save(id, completeForm("Locked", venueId, 0, "")).andExpect(status().isOk());
        uploadPdf(mvc, applicant, id, "INSURANCE_CERTIFICATE");
        mvc.perform(post("/api/v1/applications/" + id + "/submit").session(applicant).with(csrf()))
                .andExpect(status().isOk());

        mvc.perform(upload(id, "SITE_PLAN", "plan.pdf", PDF)).andExpect(status().isConflict());
    }

    @Test
    void anotherApplicantCannotSeeOrDownloadThem() throws Exception {
        long id = createDraft(mvc, applicant, "Mine");
        uploadPdf(mvc, applicant, id, "INSURANCE_CERTIFICATE");
        MockHttpSession other = signIn(mvc, "applicant2", "test-password");

        mvc.perform(get(attachments(id)).session(other)).andExpect(status().isNotFound());
        mvc.perform(get(attachments(id) + "/1/content").session(other))
                .andExpect(status().isNotFound());
        mvc.perform(
                        multipart(attachments(id))
                                .file(
                                        new MockMultipartFile(
                                                "file", "x.pdf", "application/pdf", PDF))
                                .param("kind", "SITE_PLAN")
                                .session(other)
                                .with(csrf()))
                .andExpect(status().isNotFound());
    }

    private static String attachments(long id) {
        return "/api/v1/applications/" + id + "/attachments";
    }

    private MockMultipartHttpServletRequestBuilder upload(
            long id, String kind, String filename, byte[] bytes) {
        return multipart(attachments(id))
                .file(new MockMultipartFile("file", filename, "application/octet-stream", bytes))
                .param("kind", kind)
                .session(applicant)
                .with(csrf());
    }

    private ResultActions save(long id, String json) throws Exception {
        return mvc.perform(
                put("/api/v1/applications/" + id)
                        .session(applicant)
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(json));
    }
}
