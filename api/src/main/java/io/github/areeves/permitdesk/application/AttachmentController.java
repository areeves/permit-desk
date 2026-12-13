package io.github.areeves.permitdesk.application;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/applications/{id}/attachments")
class AttachmentController {

    private final AttachmentService service;

    AttachmentController(AttachmentService service) {
        this.service = service;
    }

    @GetMapping
    List<RequirementView> list(Principal principal, @PathVariable long id) {
        return service.requirements(principal.getName(), id);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<AttachmentView> upload(
            Principal principal,
            @PathVariable long id,
            @RequestParam AttachmentKind kind,
            @RequestParam MultipartFile file) {
        AttachmentView created = service.upload(principal.getName(), id, kind, file);
        return ResponseEntity.created(
                        URI.create(
                                "/api/v1/applications/%d/attachments/%d/content"
                                        .formatted(id, created.id())))
                .body(created);
    }

    @GetMapping("/{attachmentId}/content")
    ResponseEntity<Resource> download(
            Principal principal, @PathVariable long id, @PathVariable long attachmentId) {
        AttachmentService.Download download =
                service.download(principal.getName(), id, attachmentId);
        AttachmentView attachment = download.attachment();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(attachment.contentType()))
                .contentLength(attachment.sizeBytes())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(attachment.filename(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(download.file());
    }

    @DeleteMapping("/{attachmentId}")
    ResponseEntity<Void> delete(
            Principal principal, @PathVariable long id, @PathVariable long attachmentId) {
        service.delete(principal.getName(), id, attachmentId);
        return ResponseEntity.noContent().build();
    }
}
