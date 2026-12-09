package com.tickethub.dto.request;

import com.tickethub.enums.TicketAction;
import jakarta.validation.constraints.NotNull;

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
