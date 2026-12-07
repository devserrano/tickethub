package com.tickethub.service;

import com.tickethub.dto.response.AgentOption;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * A qué agentes se les puede asignar un folio: no bloqueados, no de vacaciones y que no sean quien creó el folio
 * (ROL-14). Se usa para llenar el selector del Liberador y para validar su elección.
 */
@Component
@RequiredArgsConstructor
public class AgentDirectory {

    private static final String BASE = """
            SELECT u.idUsuario, u.numeroUsuario, CONCAT(u.nombres, ' ', u.apellidoPaterno) AS nombre,
                   (SELECT COUNT(*) FROM docTicketDetalle d JOIN docGeneral g ON g.idFolio = d.idFolio
                     WHERE d.idAgente = u.idUsuario AND g.idEstatus = 104) AS pendientes
            FROM usuarios u
            WHERE u.rol = 'AGENTE' AND u.bloqueado = 0 AND u.idUsuario <> ?
              AND NOT EXISTS (SELECT 1 FROM vacaciones v WHERE v.idUsuario = u.idUsuario AND v.activa = 1)
            """;

    private final JdbcTemplate jdbc;

    /** Los agentes disponibles, del que tiene menos pendientes al que más. `excludeUserId` es el creador del folio. */
    public List<AgentOption> available(long excludeUserId) {
        return jdbc.query(BASE + " ORDER BY pendientes ASC, u.idUsuario ASC",
                (rs, i) -> new AgentOption(rs.getLong("idUsuario"), rs.getString("numeroUsuario"),
                        rs.getString("nombre"), rs.getInt("pendientes")), excludeUserId);
    }

    public boolean isAvailable(long agentId, long excludeUserId) {
        return available(excludeUserId).stream().anyMatch(agent -> agent.id() == agentId);
    }
}
