package com.tickethub.report;

import java.time.Instant;

/** Una fila del reporte: un folio con todo lo que se muestra de él. */
public record ReportRow(long idFolio, String titulo, String categoria, String prioridad, int idEstatus, String estatus,
                        String creador, String revisor, String agente, Instant creadoEn, Instant limiteRespuestaEn,
                        Instant limiteResolucionEn, Instant primeraRespuestaEn, Instant resueltoEn, int adjuntos) {
}
