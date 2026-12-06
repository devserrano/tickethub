package com.tickethub.controller;

import com.tickethub.constants.ApiPaths;
import com.tickethub.dto.request.CreateTicketRequest;
import com.tickethub.dto.request.TicketActionRequest;
import com.tickethub.dto.response.AttachmentResponse;
import com.tickethub.dto.response.PageResponse;
import com.tickethub.dto.response.TicketResponse;
import com.tickethub.dto.response.TicketSummary;
import com.tickethub.enums.TicketScope;
import com.tickethub.security.AuthenticatedUser;
import com.tickethub.service.AttachmentService;
import com.tickethub.service.AttachmentStore;
import com.tickethub.service.TicketActionService;
import com.tickethub.service.TicketService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping(ApiPaths.TICKETS)
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final TicketActionService ticketActionService;
    private final AttachmentService attachmentService;

    /** Cualquier rol con sesión puede crear un folio (ROL-05). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse create(@Valid @RequestBody CreateTicketRequest request,
                                 @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.create(request, actor);
    }

    /** Listas de folios: `scope` = MINE (por defecto), INBOX, ASSIGNED o ALL. */
    @GetMapping
    public PageResponse<TicketSummary> list(@RequestParam(defaultValue = "MINE") TicketScope scope,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size,
                                            @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.list(scope, page, size, actor);
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.getById(id, actor);
    }

    /** Una acción del flujo: liberar, rechazar, cancelar, corregir, resolver o confirmar. */
    @PostMapping("/{id}/actions")
    public TicketResponse act(@PathVariable Long id, @Valid @RequestBody TicketActionRequest request,
                              @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketActionService.perform(id, request, actor);
    }

    /** Sube un archivo al folio (JPG, PNG o PDF de hasta 5 MB; máximo 5 por folio). */
    @PostMapping(value = "/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AttachmentResponse upload(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                                     @AuthenticationPrincipal AuthenticatedUser actor) {
        return attachmentService.upload(id, file, actor);
    }

    /** Descarga un adjunto. Siempre como archivo (attachment): el navegador nunca lo abre dentro de la página. */
    @GetMapping("/{id}/attachments/{attachmentId}")
    public ResponseEntity<byte[]> download(@PathVariable Long id, @PathVariable Long attachmentId,
                                           @AuthenticationPrincipal AuthenticatedUser actor) {
        AttachmentStore.Stored file = attachmentService.download(id, attachmentId, actor);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.tipo()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.nombre(), StandardCharsets.UTF_8).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(file.contenido());
    }
}
