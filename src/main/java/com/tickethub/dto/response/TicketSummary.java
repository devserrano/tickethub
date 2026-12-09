package com.tickethub.dto.response;

import com.tickethub.util.Folios;
import java.time.Instant;

public record TicketSummary(Long id, String folio, String titulo, Short estatusId, String estatus,
                            String etiquetaSolicitante, String prioridad, String creador, Instant creadoEn) {

    public TicketSummary(Long id, String titulo, Short estatusId, String estatus, String etiquetaSolicitante,
                         String prioridad, String creador, Instant creadoEn) {
        this(id, Folios.formato(id), titulo, estatusId, estatus, etiquetaSolicitante, prioridad, creador, creadoEn);
    }
}
