package com.tickethub.service;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Elige a qué Liberador le toca un folio (REV-01): no bloqueado, no de vacaciones, no el creador, con menos folios
 * en su bandeja (estatus 103) y, si hay empate, el que lleva más tiempo sin recibir uno.
 *
 * REV-02: antes de contar, se bloquean las filas de los Liberadores. Dos folios creados a la vez hacen fila:
 * el segundo espera a que el primero termine y ya ve el conteo actualizado, así no caen al mismo Liberador.
 * Debe llamarse dentro de una transacción READ_COMMITTED para ver lo último que otros guardaron.
 */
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

    /** El id del Liberador elegido, o vacío si no hay ninguno disponible (el folio se queda en 101, REV-03). */
    public Optional<Long> pick(long creatorId) {
        jdbc.queryForList(LOCK_LIBERADORES);
        List<Long> chosen = jdbc.queryForList(PICK, Long.class, creatorId);
        return chosen.stream().findFirst();
    }

    /** ¿Este Liberador sigue disponible (no bloqueado, no de vacaciones y no es el creador)? Para devolverle un folio corregido. */
    public boolean isAvailable(long reviewerId, long creatorId) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM usuarios u
                WHERE u.idUsuario = ? AND u.rol = 'LIBERADOR' AND u.bloqueado = 0 AND u.idUsuario <> ?
                  AND NOT EXISTS (SELECT 1 FROM vacaciones v WHERE v.idUsuario = u.idUsuario AND v.activa = 1)
                """, Integer.class, reviewerId, creatorId);
        return count != null && count > 0;
    }
}
