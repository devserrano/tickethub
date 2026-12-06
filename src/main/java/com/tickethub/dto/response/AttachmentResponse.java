package com.tickethub.dto.response;

import java.time.Instant;

/** Un archivo adjunto de un folio (sin su contenido: ese se descarga aparte). */
public record AttachmentResponse(Long id, String nombre, String tipo, int tamano, String subidoPor, Instant creadoEn) {
}
