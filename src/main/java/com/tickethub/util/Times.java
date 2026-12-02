package com.tickethub.util;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** La hora de ahora recortada a microsegundos: es la precisión de DATETIME(6), así lo guardado y lo calculado coinciden. */
public final class Times {

    private Times() {
    }

    public static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
