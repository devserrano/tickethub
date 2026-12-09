package com.tickethub.dto.response;

import java.time.Instant;

public record TicketStep(String estatus, String etiquetaSolicitante, String accion, String actor,
                         Instant iniciaEn, Instant terminaEn, boolean activo) {
}
