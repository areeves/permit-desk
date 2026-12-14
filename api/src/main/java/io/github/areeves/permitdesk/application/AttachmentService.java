package io.github.areeves.permitdesk.application;

import io.github.areeves.permitdesk.identity.User;
import io.github.areeves.permitdesk.identity.UserService;
import io.github.areeves.permitdesk.storage.FileStorage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/**
 * Documents on applications. Applicants manage their own; staff may only read them, and the caller
 * decides which staff may.
 */
@Service
public class AttachmentService {

    static final long MAX_BYTES = 10L * 1024 * 1024;

    private final ApplicationService applications;
    private final AttachmentRepository attachments;
    private final UserService users;
    private final FileStorage storage;
    private final Clock clock;

    AttachmentService(
            ApplicationService applications,
            AttachmentRepository attachments,
            UserService users,
            FileStorage storage,
            Clock clock) {
        this.applications = applications;
        this.attachments = attachments;
        this.users = users;
        this.storage = storage;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    List<RequirementView> requirements(String email, long id) {
        return requirementsOf(applications.owned(email, id));
    }

    @Transactional(readOnly = true)
    public List<RequirementView> requirementsForStaff(long id) {
        applications.findForStaff(id);
        return requirementsOf(applications.existing(id));
    }

    private List<RequirementView> requirementsOf(Application application) {
        long id = application.getId();
        Map<AttachmentKind, String> required = AttachmentRequirements.required(application);
        Map<AttachmentKind, Attachment> uploaded =
                attachments.findByApplicationId(id).stream()
                        .collect(Collectors.toMap(Attachment::getKind, Function.identity()));
        return Arrays.stream(AttachmentKind.values())
                .map(kind ->
                        new RequirementView(
                                kind,
                                kind.label(),
                                required.containsKey(kind),
                                required.get(kind),
                                Optional.ofNullable(uploaded.get(kind))
                                        .map(AttachmentView::from)
                                        .orElse(null)))
                .toList();
    }

    /** Stores the file, replacing any earlier one of the same kind. */
    @Transactional
    AttachmentView upload(String email, long id, AttachmentKind kind, MultipartFile file) {
        User user = users.requireByEmail(email);
        Application application = applications.owned(user, id);
        requireEditable(application);
        String contentType = checkedContentType(file);

        String key = store(file);
        Attachment attachment =
                attachments
                        .findByApplicationIdAndKind(id, kind)
                        .orElseGet(() -> new Attachment(application, kind));
        Optional<String> replacedKey = Optional.ofNullable(attachment.getStorageKey());
        attachment.store(
                FileChecks.displayName(file.getOriginalFilename()),
                contentType,
                file.getSize(),
                key,
                clock.instant(),
                user);
        attachments.saveAndFlush(attachment);

        afterCompletion(() -> replacedKey.ifPresent(storage::delete), () -> storage.delete(key));
        return AttachmentView.from(attachment);
    }

    @Transactional
    void delete(String email, long id, long attachmentId) {
        Application application = applications.owned(email, id);
        requireEditable(application);
        Attachment attachment = find(id, attachmentId);
        attachments.delete(attachment);
        attachments.flush();
        afterCompletion(() -> storage.delete(attachment.getStorageKey()), () -> {});
    }

    @Transactional(readOnly = true)
    Download download(String email, long id, long attachmentId) {
        applications.owned(email, id);
        return contentsOf(id, attachmentId);
    }

    @Transactional(readOnly = true)
    public Download downloadForStaff(long id, long attachmentId) {
        applications.findForStaff(id);
        return contentsOf(id, attachmentId);
    }

    private Download contentsOf(long id, long attachmentId) {
        Attachment attachment = find(id, attachmentId);
        Resource file = storage.open(attachment.getStorageKey());
        if (!file.exists()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The file is missing.");
        }
        return new Download(AttachmentView.from(attachment), file);
    }

    /** A stored file and what to call it. */
    public record Download(AttachmentView attachment, Resource file) {

        /** Always sent as a download, never shown inline. */
        public ResponseEntity<Resource> toResponse() {
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(attachment.contentType()))
                    .contentLength(attachment.sizeBytes())
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment()
                                    .filename(attachment.filename(), StandardCharsets.UTF_8)
                                    .build()
                                    .toString())
                    .body(file);
        }
    }

    private Attachment find(long applicationId, long attachmentId) {
        return attachments
                .findByIdAndApplicationId(attachmentId, applicationId)
                .orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No such file."));
    }

    private static void requireEditable(Application application) {
        if (!application.getStatus().isEditable()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Documents can only be changed while editing.");
        }
    }

    private static String checkedContentType(MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The file is empty.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(
                    HttpStatusCode.valueOf(413), "The file is larger than 10 MB.");
        }
        try (InputStream in = file.getInputStream()) {
            return FileChecks.detectType(in.readNBytes(FileChecks.SNIFF_BYTES))
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatusCode.valueOf(415),
                                    "Upload a PDF, PNG or JPEG file."));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String store(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return storage.save(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Files and database rows cannot share a transaction, so tidy up once the outcome is known. */
    private static void afterCompletion(Runnable onCommit, Runnable onRollback) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        (status == STATUS_COMMITTED ? onCommit : onRollback).run();
                    }
                });
    }
}
