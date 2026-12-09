package com.tickethub.enums;

public enum TicketAction {
    RELEASE(TicketStatus.EN_LIBERACION),
    REJECT(TicketStatus.EN_LIBERACION),
    CANCEL_REVIEW(TicketStatus.EN_LIBERACION),
    RESUBMIT(TicketStatus.RECHAZADO),
    RESOLVE(TicketStatus.EN_PROCESO),
    CONFIRM(TicketStatus.RESUELTO);

    private final TicketStatus from;

    TicketAction(TicketStatus from) {
        this.from = from;
    }

    public TicketStatus getFrom() {
        return from;
    }
}
