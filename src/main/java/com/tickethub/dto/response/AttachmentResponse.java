package com.tickethub.dto.response;

import java.time.Instant;

public record AttachmentResponse(Long id, String nombre, String tipo, int tamano, String subidoPor, Instant creadoEn) {
}
