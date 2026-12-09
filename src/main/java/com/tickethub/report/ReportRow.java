package com.tickethub.report;

import java.time.Instant;

public record ReportRow(long idFolio, String titulo, String categoria, String prioridad, int idEstatus, String estatus,
                        String creador, String revisor, String agente, Instant creadoEn, Instant limiteRespuestaEn,
                        Instant limiteResolucionEn, Instant primeraRespuestaEn, Instant resueltoEn, int adjuntos) {
}
