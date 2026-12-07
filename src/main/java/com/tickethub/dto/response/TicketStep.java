package com.tickethub.dto.response;

import java.time.Instant;

/** Un paso del historial del folio (una fila del trackeo). `actor` solo se muestra al personal (HIS-04). */
public record TicketStep(String estatus, String etiquetaSolicitante, String accion, String actor,
                         Instant iniciaEn, Instant terminaEn, boolean activo) {
}
