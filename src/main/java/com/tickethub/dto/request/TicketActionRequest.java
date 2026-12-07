package com.tickethub.dto.request;

import com.tickethub.enums.TicketAction;
import jakarta.validation.constraints.NotNull;

/**
 * Una acción sobre un folio. Cada acción usa solo sus datos:
 * RELEASE -> agentId · REJECT y CANCEL_REVIEW -> reason · RESOLVE -> solution ·
 * RESUBMIT -> titulo, descripcion e idCategoria, todos opcionales · CONFIRM -> nada.
 */
public record TicketActionRequest(
        @NotNull(message = "La acción es obligatoria")
        TicketAction action,
        Long agentId,
        String reason,
        String solution,
        String titulo,
        String descripcion,
        Short idCategoria) {
}
