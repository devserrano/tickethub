package com.tickethub.dto.response;

import java.time.Instant;

/** El detalle completo de un folio. Revisor y agente solo se muestran al personal, no a quien solo es solicitante. */
public record TicketResponse(Long id, String folio, String titulo, String descripcion, String categoria,
                             String prioridad, Short estatusId, String estatus, String etiquetaSolicitante,
                             String significadoEstatus, String numeroCreador, String numeroRevisor,
                             String numeroAgente, String solucion, Instant limiteRespuestaEn,
                             Instant limiteResolucionEn, Instant creadoEn, Instant actualizadoEn) {
}
