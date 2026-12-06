package com.tickethub.report;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consulta todos los folios y arma con ellos el archivo de Excel. */
@Service
@RequiredArgsConstructor
public class ReportService {

    private static final String QUERY = """
            SELECT g.idFolio, g.titulo, c.nombre AS categoria, p.clave AS prioridad, g.idEstatus, e.nombre AS estatus,
                   CONCAT(cr.nombres, ' ', cr.apellidoPaterno) AS creador,
                   CONCAT(rv.nombres, ' ', rv.apellidoPaterno) AS revisor,
                   CONCAT(ag.nombres, ' ', ag.apellidoPaterno) AS agente,
                   g.creadoEn, d.limiteRespuestaEn, d.limiteResolucionEn, d.primeraRespuestaEn, d.resueltoEn,
                   (SELECT COUNT(*) FROM adjuntos a WHERE a.idFolio = g.idFolio) AS adjuntos
            FROM docGeneral g
            JOIN docTicketDetalle d ON d.idFolio = g.idFolio
            JOIN categorias c ON c.idCategoria = d.idCategoria
            JOIN estatus e ON e.idEstatus = g.idEstatus
            JOIN usuarios cr ON cr.idUsuario = g.idCreador
            LEFT JOIN prioridades p ON p.idPrioridad = d.idPrioridad
            LEFT JOIN usuarios rv ON rv.idUsuario = d.idRevisor
            LEFT JOIN usuarios ag ON ag.idUsuario = d.idAgente
            ORDER BY g.idFolio
            """;

    private final JdbcTemplate jdbc;
    private final TicketReportBuilder builder = new TicketReportBuilder();

    /** El Excel con todos los folios. Quién puede pedirlo (solo el Administrador) lo decide el controlador. */
    @Transactional(readOnly = true)
    public byte[] ticketsReport() {
        List<ReportRow> rows = jdbc.query(QUERY, (rs, i) -> new ReportRow(rs.getLong("idFolio"), rs.getString("titulo"),
                rs.getString("categoria"), rs.getString("prioridad"), rs.getInt("idEstatus"), rs.getString("estatus"),
                rs.getString("creador"), rs.getString("revisor"), rs.getString("agente"),
                instant(rs.getObject("creadoEn", LocalDateTime.class)),
                instant(rs.getObject("limiteRespuestaEn", LocalDateTime.class)),
                instant(rs.getObject("limiteResolucionEn", LocalDateTime.class)),
                instant(rs.getObject("primeraRespuestaEn", LocalDateTime.class)),
                instant(rs.getObject("resueltoEn", LocalDateTime.class)), rs.getInt("adjuntos")));
        return builder.build(rows, com.tickethub.util.Times.now());
    }

    /** Las fechas se guardan en UTC. */
    private static java.time.Instant instant(LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }
}
