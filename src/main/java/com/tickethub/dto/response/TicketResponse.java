package com.tickethub.dto.response;

import java.time.Instant;
import java.util.List;

public record TicketResponse(Long id, String folio, String titulo, String descripcion, Short idCategoria, String categoria,
                             Long idCreador,
                             String prioridad, Short estatusId, String estatus, String etiquetaSolicitante,
                             String significadoEstatus, String numeroCreador, String numeroRevisor,
                             String numeroAgente, String solucion, String motivoRechazo, String motivoCancelacion,
                             Instant limiteRespuestaEn, Instant limiteResolucionEn, Instant creadoEn,
                             Instant actualizadoEn, List<String> acciones, List<TicketStep> historial,
                             List<AttachmentResponse> adjuntos) {
}
