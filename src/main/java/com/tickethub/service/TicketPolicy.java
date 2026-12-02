package com.tickethub.service;

import com.tickethub.entity.Folio;
import com.tickethub.entity.FolioDetalle;
import com.tickethub.enums.Role;
import com.tickethub.enums.TicketAction;
import com.tickethub.security.AuthenticatedUser;
import java.util.Arrays;
import java.util.List;

/**
 * Las reglas del flujo en un solo lugar (FLUJO_V1 §3 y §4): qué acciones admite cada estatus y quién puede
 * hacerlas. La usan tanto quien ejecuta la acción (para aceptarla o rechazarla) como el detalle del folio
 * (para decirle al front qué botones pintar), así los dos nunca se contradicen.
 */
public final class TicketPolicy {

    private TicketPolicy() {
    }

    /** ¿El folio está en el estatus desde el que esta acción es posible? Si no, la API responde 409. */
    public static boolean statusAllows(TicketAction action, Folio folio) {
        return folio.getIdEstatus() == action.getFrom().getId();
    }

    /** ¿Esta persona puede hacer esta acción sobre este folio? Si no, la API responde 403. */
    public static boolean actorAllows(TicketAction action, Folio folio, FolioDetalle detalle, AuthenticatedUser user) {
        boolean admin = user.getRol() == Role.ADMINISTRADOR;
        boolean owner = folio.getIdCreador().equals(user.getId());
        return switch (action) {
            // Del Liberador de la bandeja (REV-04) o del Administrador
            case RELEASE, REJECT, CANCEL_REVIEW ->
                    admin || (user.getRol() == Role.LIBERADOR && user.getId().equals(detalle.getIdRevisor()));
            // Solo el agente asignado (o el Administrador)
            case RESOLVE -> admin || (user.getRol() == Role.AGENTE && user.getId().equals(detalle.getIdAgente()));
            // Solo el dueño del folio: ni siquiera el Administrador corrige o confirma por otra persona
            case RESUBMIT, CONFIRM -> owner;
        };
    }

    /** Las acciones disponibles ahora para esta persona (lo que el front pinta como botones). */
    public static List<TicketAction> available(Folio folio, FolioDetalle detalle, AuthenticatedUser user) {
        return Arrays.stream(TicketAction.values())
                .filter(action -> statusAllows(action, folio) && actorAllows(action, folio, detalle, user))
                .toList();
    }
}
