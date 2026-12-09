package com.tickethub.service;

import com.tickethub.entity.Folio;
import com.tickethub.entity.FolioDetalle;
import com.tickethub.enums.Role;
import com.tickethub.enums.TicketAction;
import com.tickethub.security.AuthenticatedUser;
import java.util.Arrays;
import java.util.List;

// quien puede hacer cada accion segun el estatus
public final class TicketPolicy {

    private TicketPolicy() {
    }

    public static boolean statusAllows(TicketAction action, Folio folio) {
        return folio.getIdEstatus() == action.getFrom().getId();
    }

    public static boolean actorAllows(TicketAction action, Folio folio, FolioDetalle detalle, AuthenticatedUser user) {
        boolean admin = user.getRol() == Role.ADMINISTRADOR;
        boolean owner = folio.getIdCreador().equals(user.getId());
        return switch (action) {
            case RELEASE, REJECT, CANCEL_REVIEW ->
                    admin || (user.getRol() == Role.LIBERADOR && user.getId().equals(detalle.getIdRevisor()));
            case RESOLVE -> admin || (user.getRol() == Role.AGENTE && user.getId().equals(detalle.getIdAgente()));
            case RESUBMIT, CONFIRM -> owner;
        };
    }

    public static List<TicketAction> available(Folio folio, FolioDetalle detalle, AuthenticatedUser user) {
        return Arrays.stream(TicketAction.values())
                .filter(action -> statusAllows(action, folio) && actorAllows(action, folio, detalle, user))
                .toList();
    }
}
