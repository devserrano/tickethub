package com.tickethub.dto.response;

import java.util.List;

/**
 * Los números del tablero de quien lo pide: solo cuentan los folios que esa persona puede ver.
 * `paraTi` son los folios que le tocan ahora (según su rol) y `paraTiEtiqueta` dice qué son.
 */
public record DashboardResponse(int total, int abiertos, int enAtencion, int resueltos, int vencidos,
                                int paraTi, String paraTiEtiqueta, List<StatusCount> porEstatus,
                                List<TicketSummary> recientes) {

    /** Cuántos folios hay en un estatus. */
    public record StatusCount(Short idEstatus, String nombre, String etiquetaSolicitante, int cantidad) {
    }
}
