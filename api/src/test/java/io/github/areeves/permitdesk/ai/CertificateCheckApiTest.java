package io.github.areeves.permitdesk.ai;

import static io.github.areeves.permitdesk.TestSessions.signIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.areeves.permitdesk.TestDatabase;
import io.github.areeves.permitdesk.application.ApplicationFixtures;
import io.github.areeves.permitdesk.application.AttachmentKind;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

// The scheduled run is pushed out of the way, so each test decides when the worker runs.
@SpringBootTest(
        properties = {
            "app.demo-users.password=test-password",
            "app.storage.directory=target/test-uploads",
            "app.ai.jobs.poll-delay=24h"
        })
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class CertificateCheckApiTest {

    /** The history lists the newest check first. */
    private static final String NEWEST = "$.certificateChecks[0]";

    private static final String EARLIER = "$.certificateChecks[1]";

    private static final byte[] PNG = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0
    };

    @Autowired private MockMvc mvc;
    @Autowired private CertificateCheckWorker worker;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private CertificateExtractor extractor;

    private MockHttpSession applicant;
    private long id;
    private long version;

    @BeforeEach
    void startADraft() throws Exception {
        // The scheduler may have run once at startup; nothing from another test may be waiting.
        jdbc.update("delete from certificate_check");
        applicant = signIn(mvc, "applicant", "test-password");
        id = ApplicationFixtures.createDraft(mvc, applicant, "Spring Fair");
        save("Pat Organizer");
    }

    @Test
    void thereIsNoCheckUntilACertificateIsUploaded() throws Exception {
        read().andExpect(jsonPath("$.status").value("NONE"));
    }

    @Test
    void uploadingAPdfQueuesACheckThatStaysPendingUntilTheWorkerRuns() throws Exception {
        uploadCertificate(textPdf("Insured: Pat Organizer"));

        read().andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void theWorkerReadsTheCertificateAndTheFlagsComeFromJava() throws Exception {
        uploadCertificate(textPdf("Insured: Someone Else Ltd"));
        modelReads("Someone Else Ltd", "500000", "2027-05-31");

        worker.runNext();

        verify(extractor).extract(contains("Someone Else Ltd"));
        read().andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.details.insuredName.value").value("Someone Else Ltd"))
                .andExpect(jsonPath("$.flags.length()").value(3))
                .andExpect(jsonPath("$.flags[0].code").value("EXPIRES_BEFORE_TEARDOWN"))
                .andExpect(jsonPath("$.flags[1].code").value("DIFFERENT_ORGANIZER"))
                .andExpect(jsonPath("$.flags[2].code").value("COVERAGE_BELOW_MINIMUM"));
    }

    @Test
    void aCertificateThatMeetsEveryRuleHasNoFlags() throws Exception {
        uploadCertificate(textPdf("Insured: Pat Organizer"));
        modelReads("Pat Organizer", "1000000", "2027-12-31");

        worker.runNext();

        read().andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.flags.length()").value(0));
    }

    @Test
    void flagsFollowLaterEditsToTheApplication() throws Exception {
        uploadCertificate(textPdf("Insured: Someone Else Ltd"));
        modelReads("Someone Else Ltd", "1000000", "2027-12-31");
        worker.runNext();
        read().andExpect(jsonPath("$.flags[0].code").value("DIFFERENT_ORGANIZER"));

        save("Someone Else Ltd");

        read().andExpect(jsonPath("$.flags.length()").value(0));
    }

    @Test
    void aPhotoOrScanIsUnreadableAtOnceAndNeverReachesTheModel() throws Exception {
        mvc.perform(upload(PNG, "scan.png", "image/png")).andExpect(status().isCreated());

        read().andExpect(jsonPath("$.status").value("UNREADABLE"));
        worker.runNext();
        verifyNoInteractions(extractor);
    }

    @Test
    void aPdfWithNoTextIsUnreadableOnceTheWorkerHasLookedAtIt() throws Exception {
        uploadCertificate(CertificatePdfs.blank());
        read().andExpect(jsonPath("$.status").value("PENDING"));

        worker.runNext();

        read().andExpect(jsonPath("$.status").value("UNREADABLE"));
        verifyNoInteractions(extractor);
    }

    @Test
    void aFailedCheckCanBeRepeated() throws Exception {
        uploadCertificate(textPdf("Insured: Pat Organizer"));
        doThrow(new AiProviderException("down", null)).when(extractor).extract(any());
        worker.runNext();
        read().andExpect(jsonPath("$.status").value("FAILED"));

        repeatCheck()
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"));
        modelReads("Pat Organizer", "1000000", "2027-12-31");
        worker.runNext();

        read().andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void onlyAFailedCheckCanBeRepeated() throws Exception {
        uploadCertificate(textPdf("Insured: Pat Organizer"));

        repeatCheck().andExpect(status().isConflict());
    }

    @Test
    void aNewCertificateStartsANewCheck() throws Exception {
        uploadCertificate(textPdf("Insured: Pat Organizer"));
        modelReads("Pat Organizer", "1000000", "2027-12-31");
        worker.runNext();
        read().andExpect(jsonPath("$.status").value("DONE"));

        uploadCertificate(textPdf("Insured: Pat Organizer, renewed"));

        read().andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void removingTheCertificateRemovesItsCheck() throws Exception {
        removeCertificate(uploadCertificate(textPdf("Insured: Pat Organizer")));

        read().andExpect(jsonPath("$.status").value("NONE"));
        worker.runNext();
        verify(extractor, never()).extract(any());
    }

    @Test
    void removingTheCertificateKeepsItsFinishedCheckAsHistory() throws Exception {
        String uploaded = uploadCertificate(textPdf("Insured: Pat Organizer"));
        modelReads("Pat Organizer", "1000000", "2027-12-31");
        worker.runNext();

        removeCertificate(uploaded);

        var retired =
                jdbc.queryForObject(
                        "select count(*) from certificate_check"
                                + " where application_id = ? and retired_at is not null",
                        Integer.class,
                        id);
        assertThat(retired).isEqualTo(1);
    }

    @Test
    void aCheckThatWasReplacedBeforeItRanIsDroppedAndNeverRuns() throws Exception {
        uploadCertificate(textPdf("Insured: First Holder"));
        uploadCertificate(textPdf("Insured: Second Holder"));
        modelReads("Second Holder", "1000000", "2027-12-31");

        worker.runNext();

        read().andExpect(jsonPath("$.status").value("DONE"));
        verify(extractor).extract(contains("Second Holder"));
        var rows =
                jdbc.queryForObject(
                        "select count(*) from certificate_check where application_id = ?",
                        Integer.class,
                        id);
        assertThat(rows).isEqualTo(1);
    }

    @Test
    void aNewCertificateKeepsTheEarlierCheckAsHistory() throws Exception {
        uploadCertificate(textPdf("Insured: Pat Organizer"));
        modelReads("Pat Organizer", "1000000", "2027-12-31");
        worker.runNext();
        uploadCertificate(textPdf("Insured: Pat Organizer, renewed"));
        submitApplication();

        history()
                .andExpect(jsonPath("$.certificateChecks.length()").value(2))
                .andExpect(jsonPath(NEWEST + ".status").value("PENDING"))
                .andExpect(jsonPath(NEWEST + ".retiredAt").doesNotExist())
                .andExpect(jsonPath(EARLIER + ".status").value("DONE"))
                .andExpect(jsonPath(EARLIER + ".retiredAt").exists());
    }

    @Test
    void theHistoryKeepsTheTextTheModelSaw() throws Exception {
        uploadCertificate(textPdf("Insured: Someone Else Ltd"));
        modelReads("Someone Else Ltd", "500000", "2027-05-31");
        worker.runNext();
        submitApplication();

        String body = history().andReturn().getResponse().getContentAsString();

        String text = JsonPath.read(body, NEWEST + ".sourceText");
        assertThat(text).contains("Someone Else Ltd");
    }

    @Test
    void onlyCoordinatorsReadTheHistory() throws Exception {
        MockHttpSession reviewer = signIn(mvc, "fire", "test-password");

        mvc.perform(get(historyPath()).session(applicant)).andExpect(status().isForbidden());
        mvc.perform(get(historyPath()).session(reviewer)).andExpect(status().isForbidden());
    }

    @Test
    void theHistoryOfAnApplicationThatDoesNotExistIsNotFound() throws Exception {
        MockHttpSession coordinator = signIn(mvc, "coordinator", "test-password");

        mvc.perform(get("/api/v1/coordinator/applications/999999/ai-history").session(coordinator))
                .andExpect(status().isNotFound());
    }

    @Test
    void aCoordinatorSeesTheCheckAndFlagsDoNotStopSubmitting() throws Exception {
        uploadCertificate(textPdf("Insured: Someone Else Ltd"));
        modelReads("Someone Else Ltd", "500000", "2027-05-31");
        worker.runNext();
        uploadEverythingElse();

        mvc.perform(post("/api/v1/applications/" + id + "/submit").session(applicant).with(csrf()))
                .andExpect(status().isOk());

        MockHttpSession coordinator = signIn(mvc, "coordinator", "test-password");
        mvc.perform(get(coordinatorPath()).session(coordinator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.flags.length()").value(3));
    }

    @Test
    void reviewersCannotSeeTheCheck() throws Exception {
        MockHttpSession reviewer = signIn(mvc, "fire", "test-password");

        mvc.perform(get(path()).session(reviewer)).andExpect(status().isForbidden());
        mvc.perform(get(coordinatorPath()).session(reviewer)).andExpect(status().isForbidden());
    }

    @Test
    void anotherApplicantCannotSeeTheCheck() throws Exception {
        MockHttpSession other = signIn(mvc, "applicant2", "test-password");

        mvc.perform(get(path()).session(other)).andExpect(status().isNotFound());
    }

    @Test
    void anApplicationThatDoesNotExistIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/applications/999999/certificate-check").session(applicant))
                .andExpect(status().isNotFound());
    }

    private void modelReads(String insured, String coverage, String until) {
        var details =
                new CertificateDetails(
                        new Extracted<>(insured, null),
                        new Extracted<>(new BigDecimal(coverage), null),
                        new Extracted<>(LocalDate.of(2027, 1, 1), null),
                        new Extracted<>(LocalDate.parse(until), null));
        var call = new AiCall("test", "test-v1", Duration.ZERO, 0, 0);
        doReturn(new AiResult<>(details, call)).when(extractor).extract(any());
    }

    private static byte[] textPdf(String line) throws IOException {
        return CertificatePdfs.withText("Certificate of Liability Insurance", line);
    }

    /** Saves the details a certificate is compared with. The organizer is the one that varies. */
    private void save(String organizer) throws Exception {
        long venueId = ApplicationFixtures.firstVenueId(mvc, applicant);
        String form =
                ApplicationFixtures.completeForm("Spring Fair", venueId, version, "")
                        .replace("Pat Organizer", organizer);
        String saved =
                mvc.perform(
                                put("/api/v1/applications/" + id)
                                        .session(applicant)
                                        .with(csrf())
                                        .contentType(APPLICATION_JSON)
                                        .content(form))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        version = ((Number) JsonPath.read(saved, "$.version")).longValue();
    }

    private String uploadCertificate(byte[] pdf) throws Exception {
        return mvc.perform(upload(pdf, "certificate.pdf", "application/pdf"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private void uploadEverythingElse() throws Exception {
        for (AttachmentKind kind : AttachmentKind.values()) {
            if (kind != AttachmentKind.INSURANCE_CERTIFICATE) {
                ApplicationFixtures.uploadPdf(mvc, applicant, id, kind.name());
            }
        }
    }

    private MockMultipartHttpServletRequestBuilder upload(
            byte[] bytes, String filename, String contentType) {
        return multipart("/api/v1/applications/" + id + "/attachments")
                .file(new MockMultipartFile("file", filename, contentType, bytes))
                .param("kind", AttachmentKind.INSURANCE_CERTIFICATE.name())
                .session(applicant)
                .with(csrf());
    }

    private String path() {
        return "/api/v1/applications/" + id + "/certificate-check";
    }

    private String coordinatorPath() {
        return "/api/v1/coordinator/applications/" + id + "/certificate-check";
    }

    private String historyPath() {
        return "/api/v1/coordinator/applications/" + id + "/ai-history";
    }

    /** A coordinator reads the history. Coordinators only see applications that were submitted. */
    private ResultActions history() throws Exception {
        MockHttpSession coordinator = signIn(mvc, "coordinator", "test-password");
        return mvc.perform(get(historyPath()).session(coordinator)).andExpect(status().isOk());
    }

    private void submitApplication() throws Exception {
        uploadEverythingElse();
        mvc.perform(post("/api/v1/applications/" + id + "/submit").session(applicant).with(csrf()))
                .andExpect(status().isOk());
    }

    private void removeCertificate(String uploaded) throws Exception {
        long attachmentId = ((Number) JsonPath.read(uploaded, "$.id")).longValue();
        mvc.perform(
                        delete("/api/v1/applications/" + id + "/attachments/" + attachmentId)
                                .session(applicant)
                                .with(csrf()))
                .andExpect(status().isNoContent());
    }

    private ResultActions read() throws Exception {
        return mvc.perform(get(path()).session(applicant));
    }

    private ResultActions repeatCheck() throws Exception {
        return mvc.perform(post(path()).session(applicant).with(csrf()));
    }
}
