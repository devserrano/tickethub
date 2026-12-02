package com.tickethub.service;

import com.tickethub.entity.Folio;
import com.tickethub.entity.FolioDetalle;
import com.tickethub.security.AuthenticatedUser;

/**
 * Quién puede ver un folio (ROL-06 a ROL-09). Si no puede, la API responde 404 y no 403: no se revela que existe.
 * El ADMINISTRADOR ve todo; cualquiera ve los que creó; el LIBERADOR, los de su bandeja; el AGENTE, los asignados.
 */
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
