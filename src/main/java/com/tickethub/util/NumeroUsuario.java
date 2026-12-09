package com.tickethub.util;

import java.util.UUID;

public final class NumeroUsuario {

    private NumeroUsuario() {
    }

    public static String temporal() {
        return String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits() % 1_000_000_000_000_000_000L));
    }

    public static String definitivo(long idUsuario) {
        return String.valueOf(4000 + idUsuario);
    }
}
