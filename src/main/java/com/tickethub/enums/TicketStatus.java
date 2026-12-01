package com.tickethub.enums;

/**
 * Los 8 estatus del flujo solicitudTicket. El id y el reloj de SLA viven en la tabla `estatus`;
 * aquí se repiten para el código y una prueba automática compara el enum con la tabla (R11).
 * Las transiciones válidas se validan en el service de folios (cualquier otra responde 409).
 */
public enum TicketStatus {
    ENVIADO(101, SlaClock.CORRE),
    RECHAZADO(102, SlaClock.PAUSADO),
    EN_LIBERACION(103, SlaClock.CORRE),
    EN_PROCESO(104, SlaClock.CORRE),
    EN_ESPERA(105, SlaClock.PAUSADO),
    RESUELTO(106, SlaClock.DETENIDO),
    CERRADO(107, SlaClock.DETENIDO),
    CANCELADO(108, SlaClock.DETENIDO);

    public enum SlaClock { CORRE, PAUSADO, DETENIDO }

    private final int id;
    private final SlaClock clock;

    TicketStatus(int id, SlaClock clock) {
        this.id = id;
        this.clock = clock;
    }

    public int getId() {
        return id;
    }

    public SlaClock getClock() {
        return clock;
    }

    public boolean isFinal() {
        return this == CERRADO || this == CANCELADO;
    }
}
