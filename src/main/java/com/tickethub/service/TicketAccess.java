package com.tickethub.service;

import com.tickethub.entity.Folio;
import com.tickethub.entity.FolioDetalle;
import com.tickethub.security.AuthenticatedUser;

// quien puede ver cada folio (si no puede, 404)
public final class TicketAccess {

    private TicketAccess() {
    }

    public static boolean canView(Folio folio, FolioDetalle detalle, AuthenticatedUser user) {
        if (user.getRol() == com.tickethub.enums.Role.ADMINISTRADOR) {
            return true;
        }
        if (folio.getIdCreador().equals(user.getId())) {
            return true;
        }
        return switch (user.getRol()) {
            case LIBERADOR -> user.getId().equals(detalle.getIdRevisor());
            case AGENTE -> user.getId().equals(detalle.getIdAgente());
            default -> false;
        };
    }
}
