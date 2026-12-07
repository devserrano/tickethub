package com.tickethub.dto.response;

import com.tickethub.util.Folios;
import java.time.Instant;

/** Una fila de la lista de folios. */
public record TicketSummary(Long id, String folio, String titulo, Short estatusId, String estatus,
                            String etiquetaSolicitante, String prioridad, String creador, Instant creadoEn) {

    /** Constructor que usa la consulta (JPQL): el folio visible se arma aquí a partir del número. */
    public TicketSummary(Long id, String titulo, Short estatusId, String estatus, String etiquetaSolicitante,
                         String prioridad, String creador, Instant creadoEn) {
        this(id, Folios.formato(id), titulo, estatusId, estatus, etiquetaSolicitante, prioridad, creador, creadoEn);
    }
}
