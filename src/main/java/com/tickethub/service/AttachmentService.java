package com.tickethub.service;

import com.tickethub.dto.response.AttachmentResponse;
import com.tickethub.security.AuthenticatedUser;
import org.springframework.web.multipart.MultipartFile;

public interface AttachmentService {

    /**
     * Sube un archivo al folio. 404 si no puede ver el folio; 409 si el folio ya está cerrado o cancelado, o ya tiene
     * 5 archivos; 400 si el archivo está vacío, pesa más de 5 MB o no es JPG, PNG ni PDF (se revisa su contenido).
     */
    AttachmentResponse upload(Long ticketId, MultipartFile file, AuthenticatedUser actor);

    /** El archivo para descargar. 404 si no puede ver el folio o el archivo no es de ese folio. */
    AttachmentStore.Stored download(Long ticketId, Long attachmentId, AuthenticatedUser actor);
}
