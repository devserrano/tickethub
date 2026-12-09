package com.tickethub.service;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// elige al liberador con menos folios
@Component
@RequiredArgsConstructor
public class ReviewerAssigner {

    private static final String LOCK_LIBERADORES =
            "SELECT idUsuario FROM usuarios WHERE rol = 'LIBERADOR' AND bloqueado = 0 FOR UPDATE";

    private static final String PICK = """
            SELECT u.idUsuario
            FROM usuarios u
            WHERE u.rol = 'LIBERADOR' AND u.bloqueado = 0 AND u.idUsuario <> ?
              AND NOT EXISTS (SELECT 1 FROM vacaciones v WHERE v.idUsuario = u.idUsuario AND v.activa = 1)
            ORDER BY
              (SELECT COUNT(*) FROM bpmInstanceTracker t
                WHERE t.activo = 1 AND t.idEstatus = 103 AND t.idUsuarioAsignado = u.idUsuario) ASC,
              (SELECT MAX(t2.iniciaEn) FROM bpmInstanceTracker t2
                WHERE t2.idEstatus = 103 AND t2.idUsuarioAsignado = u.idUsuario) ASC,
              u.idUsuario ASC
            LIMIT 1
            """;

    private final JdbcTemplate jdbc;

    public Optional<Long> pick(long creatorId) {
        // bloqueo para que dos folios no caigan al mismo tiempo
        jdbc.queryForList(LOCK_LIBERADORES);
        List<Long> chosen = jdbc.queryForList(PICK, Long.class, creatorId);
        return chosen.stream().findFirst();
    }

    public boolean isAvailable(long reviewerId, long creatorId) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM usuarios u
                WHERE u.idUsuario = ? AND u.rol = 'LIBERADOR' AND u.bloqueado = 0 AND u.idUsuario <> ?
                  AND NOT EXISTS (SELECT 1 FROM vacaciones v WHERE v.idUsuario = u.idUsuario AND v.activa = 1)
                """, Integer.class, reviewerId, creatorId);
        return count != null && count > 0;
    }
}
