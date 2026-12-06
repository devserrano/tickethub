package com.tickethub.service.impl;

import com.tickethub.dto.response.AttachmentResponse;
import com.tickethub.entity.Folio;
import com.tickethub.entity.FolioDetalle;
import com.tickethub.enums.Role;
import com.tickethub.enums.TicketStatus;
import com.tickethub.exception.ConflictException;
import com.tickethub.exception.InvalidFieldException;
import com.tickethub.exception.ResourceNotFoundException;
import com.tickethub.repository.FolioDetalleRepository;
import com.tickethub.repository.FolioRepository;
import com.tickethub.security.AuthenticatedUser;
import com.tickethub.service.AttachmentRules;
import com.tickethub.service.AttachmentService;
import com.tickethub.service.AttachmentStore;
import com.tickethub.service.TicketAccess;
import com.tickethub.util.Times;
import java.io.IOException;
import java.io.UncheckedIOException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class AttachmentServiceImpl implements AttachmentService {

    private final FolioRepository folioRepository;
    private final FolioDetalleRepository detalleRepository;
    private final AttachmentStore store;

    @Override
    @Transactional
    public AttachmentResponse upload(Long ticketId, MultipartFile file, AuthenticatedUser actor) {
        Folio folio = visibleFolio(ticketId, actor);
        if (folio.getIdEstatus() == TicketStatus.CERRADO.getId() || folio.getIdEstatus() == TicketStatus.CANCELADO.getId()) {
            throw new ConflictException("El folio ya terminó y no admite más archivos.");
        }
        if (file == null || file.isEmpty()) {
            throw new InvalidFieldException("file", "Elige un archivo");
        }
        if (file.getSize() > AttachmentRules.MAX_BYTES) {
            throw new InvalidFieldException("file", "El archivo pesa más de 5 MB");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        // El tipo sale del contenido, no de lo que el navegador dice: así no se cuela un .exe con nombre de .pdf
        String type = AttachmentRules.detectType(content)
                .orElseThrow(() -> new InvalidFieldException("file", "Solo se aceptan imágenes JPG o PNG y archivos PDF"));
        if (store.count(ticketId) >= AttachmentRules.MAX_PER_TICKET) {
            throw new ConflictException("El folio ya tiene " + AttachmentRules.MAX_PER_TICKET + " archivos, que es el máximo.");
        }

        long id = store.save(ticketId, actor.getId(), AttachmentRules.safeName(file.getOriginalFilename()), type, content);
        return store.list(ticketId, actor.getRol() != Role.SOLICITANTE, actor.getId()).stream()
                .filter(a -> a.id() == id).findFirst().orElseThrow();
    }

    @Override
    @Transactional(readOnly = true)
    public AttachmentStore.Stored download(Long ticketId, Long attachmentId, AuthenticatedUser actor) {
        visibleFolio(ticketId, actor);
        return store.find(ticketId, attachmentId).orElseThrow(() -> new ResourceNotFoundException("Archivo no encontrado"));
    }

    /** El folio, solo si quien pregunta puede verlo; si no, 404 (no se revela que existe). */
    private Folio visibleFolio(Long ticketId, AuthenticatedUser actor) {
        Folio folio = folioRepository.findById(ticketId).orElseThrow(() -> new ResourceNotFoundException("Folio no encontrado"));
        FolioDetalle detalle = detalleRepository.findById(ticketId).orElseThrow(() -> new ResourceNotFoundException("Folio no encontrado"));
        if (!TicketAccess.canView(folio, detalle, actor)) {
            throw new ResourceNotFoundException("Folio no encontrado");
        }
        return folio;
    }
}
