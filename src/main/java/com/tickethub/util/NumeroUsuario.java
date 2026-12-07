package com.tickethub.util;

import java.util.UUID;

/**
 * El número de usuario es 4000 + id, pero el id solo se conoce después de guardar. Por eso se guarda
 * primero con un valor temporal ÚNICO (si fuera el mismo para todos, dos altas a la vez chocarían en el
 * índice único; R5) y luego, en la misma transacción, se reemplaza por el definitivo.
 */
public final class NumeroUsuario {

    private NumeroUsuario() {
    }

    /** Hasta 19 dígitos: cabe en VARCHAR(20). Un UUID completo (36) no cabría. */
    public static String temporal() {
        return String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits() % 1_000_000_000_000_000_000L));
    }

    public static String definitivo(long idUsuario) {
        return String.valueOf(4000 + idUsuario);
    }
}
