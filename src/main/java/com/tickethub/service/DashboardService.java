package com.tickethub.service;

import com.tickethub.dto.response.DashboardResponse;
import com.tickethub.dto.response.DashboardResponse.StatusCount;
import com.tickethub.dto.response.TicketSummary;
import com.tickethub.entity.Estatus;
import com.tickethub.enums.Role;
import com.tickethub.repository.EstatusRepository;
import com.tickethub.security.AuthenticatedUser;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Los números del tablero. Cuenta SOLO los folios que quien pregunta puede ver (las mismas reglas que
 * TicketAccess): el Administrador, todos; los demás, los que crearon, los de su bandeja o los que tienen asignados.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final short FLUJO_SOLICITUD_TICKET = 1;
    private static final int RECENT = 5;

    /** Qué folios ve cada quien. Los `?` se llenan con el id del usuario, tres veces (creador, revisor y agente). */
    // Llevan un espacio al inicio a propósito: los bloques de texto de Java borran el espacio al final de "WHERE ",
    // y sin él quedaría "WHERE1 = 1" (error de SQL que solo le pasaba al Administrador).
    private static final String VISIBLE_ALL = " 1 = 1";
    private static final String VISIBLE_OWN = " (g.idCreador = ? OR d.idRevisor = ? OR d.idAgente = ?)";

    private final JdbcTemplate jdbc;
    private final EstatusRepository estatusRepository;

    @Transactional(readOnly = true)
    public DashboardResponse get(AuthenticatedUser user) {
        boolean admin = user.getRol() == Role.ADMINISTRADOR;
        String visible = admin ? VISIBLE_ALL : VISIBLE_OWN;
        Object[] visibleParams = admin ? new Object[0] : new Object[]{user.getId(), user.getId(), user.getId()};

        // Folios y vencidos por estatus (vencido = sigue abierto y ya pasó su límite de resolución)
        Map<Short, int[]> counts = new HashMap<>(); // idEstatus -> {cantidad, vencidos}
        Object[] countParams = concat(new Object[]{LocalDateTime.now(ZoneOffset.UTC)}, visibleParams);
        jdbc.query("""
                SELECT g.idEstatus, COUNT(*) AS n,
                       SUM(CASE WHEN g.idEstatus BETWEEN 101 AND 105 AND d.limiteResolucionEn IS NOT NULL
                                 AND d.limiteResolucionEn < ? THEN 1 ELSE 0 END) AS vencidos
                FROM docGeneral g JOIN docTicketDetalle d ON d.idFolio = g.idFolio
                WHERE """ + visible + " GROUP BY g.idEstatus", rs -> {
            counts.put(rs.getShort("idEstatus"), new int[]{rs.getInt("n"), rs.getInt("vencidos")});
        }, countParams);

        // Todos los estatus del flujo, aunque no tengan folios (la barra los muestra en cero)
        List<StatusCount> byStatus = estatusRepository.findAll().stream()
                .filter(e -> e.getIdFlujo() == FLUJO_SOLICITUD_TICKET)
                .sorted(Comparator.comparing(Estatus::getId))
                .map(e -> new StatusCount(e.getId(), e.getNombre(), e.getEtiquetaSolicitante(),
                        counts.getOrDefault(e.getId(), new int[]{0, 0})[0]))
                .toList();

        int total = counts.values().stream().mapToInt(c -> c[0]).sum();
        int open = sumStatuses(counts, 101, 105);
        int resolved = sumStatuses(counts, 106, 107);
        int overdue = counts.values().stream().mapToInt(c -> c[1]).sum();
        int inProgress = counts.getOrDefault((short) 104, new int[]{0, 0})[0];

        List<TicketSummary> recent = jdbc.query("""
                SELECT g.idFolio, g.titulo, g.idEstatus, e.nombre AS estatus, e.etiquetaSolicitante, p.clave AS prioridad,
                       CONCAT(c.nombres, ' ', c.apellidoPaterno) AS creador, g.creadoEn
                FROM docGeneral g
                JOIN docTicketDetalle d ON d.idFolio = g.idFolio
                JOIN estatus e ON e.idEstatus = g.idEstatus
                JOIN usuarios c ON c.idUsuario = g.idCreador
                LEFT JOIN prioridades p ON p.idPrioridad = d.idPrioridad
                WHERE """ + visible + " ORDER BY g.creadoEn DESC, g.idFolio DESC LIMIT " + RECENT,
                (rs, i) -> new TicketSummary(rs.getLong("idFolio"), rs.getString("titulo"), rs.getShort("idEstatus"),
                        rs.getString("estatus"), rs.getString("etiquetaSolicitante"), rs.getString("prioridad"),
                        rs.getString("creador"), rs.getObject("creadoEn", LocalDateTime.class).toInstant(ZoneOffset.UTC)),
                visibleParams);

        return new DashboardResponse(total, open, inProgress, resolved, overdue, forYou(user), forYouLabel(user.getRol()), byStatus, recent);
    }

    /** Lo que le toca hacer ahora a esta persona: lo de su rol, más lo suyo que espera una respuesta suya (102 o 106). */
    private int forYou(AuthenticatedUser user) {
        String roleCondition = switch (user.getRol()) {
            case ADMINISTRADOR -> "g.idEstatus = 101";
            case LIBERADOR -> "(g.idEstatus = 103 AND d.idRevisor = ?)";
            case AGENTE -> "(g.idEstatus = 104 AND d.idAgente = ?)";
            case SOLICITANTE -> "1 = 0";
        };
        boolean needsId = user.getRol() == Role.LIBERADOR || user.getRol() == Role.AGENTE;
        Object[] params = needsId ? new Object[]{user.getId(), user.getId()} : new Object[]{user.getId()};
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM docGeneral g JOIN docTicketDetalle d ON d.idFolio = g.idFolio
                WHERE (""" + roleCondition + " OR (g.idCreador = ? AND g.idEstatus IN (102, 106)))", Integer.class, params);
        return count == null ? 0 : count;
    }

    private static String forYouLabel(Role rol) {
        return switch (rol) {
            case ADMINISTRADOR -> "Sin Liberador asignado o esperando tu acción";
            case LIBERADOR -> "En tu bandeja o esperando tu acción";
            case AGENTE -> "Por resolver o esperando tu acción";
            case SOLICITANTE -> "Esperan tu corrección o tu confirmación";
        };
    }

    private static int sumStatuses(Map<Short, int[]> counts, int from, int to) {
        return counts.entrySet().stream().filter(e -> e.getKey() >= from && e.getKey() <= to).mapToInt(e -> e.getValue()[0]).sum();
    }

    private static Object[] concat(Object[] first, Object[] second) {
        Object[] all = new Object[first.length + second.length];
        System.arraycopy(first, 0, all, 0, first.length);
        System.arraycopy(second, 0, all, first.length, second.length);
        return all;
    }
}
