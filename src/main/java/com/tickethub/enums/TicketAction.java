package com.tickethub.enums;

/**
 * Las acciones que una persona puede hacer sobre un folio (FLUJO_V1 §3). Cada una pide un estatus de origen;
 * quién puede hacerla lo decide TicketPolicy.
 */
public enum TicketAction {
    RELEASE(TicketStatus.EN_LIBERACION),          // 103 -> 104: el Liberador lo asigna a un agente
    REJECT(TicketStatus.EN_LIBERACION),           // 103 -> 102: el Liberador pide una corrección
    CANCEL_REVIEW(TicketStatus.EN_LIBERACION),    // 103 -> 108: el Liberador lo cancela
    RESUBMIT(TicketStatus.RECHAZADO),             // 102 -> 103: el dueño lo corrige y lo reenvía
    RESOLVE(TicketStatus.EN_PROCESO),             // 104 -> 106: el agente da la solución
    CONFIRM(TicketStatus.RESUELTO);               // 106 -> 107: el dueño confirma y se cierra

    private final TicketStatus from;

    TicketAction(TicketStatus from) {
        this.from = from;
    }

    public TicketStatus getFrom() {
        return from;
    }
}
