package com.tickethub.service;

import com.tickethub.dto.request.TicketActionRequest;
import com.tickethub.dto.response.TicketResponse;
import com.tickethub.security.AuthenticatedUser;

public interface TicketActionService {

    /**
     * Ejecuta una acción del flujo sobre un folio. 404 si no existe o no lo puede ver; 403 si no le toca hacer esa
     * acción; 409 si el folio no está en el estatus que la permite o alguien lo cambió antes; 400 si faltan datos.
     */
    TicketResponse perform(Long id, TicketActionRequest request, AuthenticatedUser actor);
}
