package com.tickethub.dto.response;

import java.time.Instant;
import java.util.List;

/**
 * El detalle completo de un folio. `acciones` son los botones que esta persona puede pulsar ahora, y
 * `historial` el recorrido del folio. Revisor, agente y los nombres del historial solo se muestran al personal,
 * no a quien solo es solicitante.
 */
public record TicketResponse(Long id, String folio, String titulo, String descripcion, Short idCategoria, String categoria,
                             Long idCreador,
                             String prioridad, Short estatusId, String estatus, String etiquetaSolicitante,
                             String significadoEstatus, String numeroCreador, String numeroRevisor,
                             String numeroAgente, String solucion, String motivoRechazo, String motivoCancelacion,
                             Instant limiteRespuestaEn, Instant limiteResolucionEn, Instant creadoEn,
                             Instant actualizadoEn, List<String> acciones, List<TicketStep> historial,
                             List<AttachmentResponse> adjuntos) {
}
