package com.tickethub.dto.response;

import java.util.List;

public record DashboardResponse(int total, int abiertos, int enAtencion, int resueltos, int vencidos,
                                int paraTi, String paraTiEtiqueta, List<StatusCount> porEstatus,
                                List<TicketSummary> recientes) {

    public record StatusCount(Short idEstatus, String nombre, String etiquetaSolicitante, int cantidad) {
    }
}
