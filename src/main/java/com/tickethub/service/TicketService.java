package com.tickethub.service;

import com.tickethub.dto.request.CreateTicketRequest;
import com.tickethub.dto.response.PageResponse;
import com.tickethub.dto.response.TicketResponse;
import com.tickethub.dto.response.TicketSummary;
import com.tickethub.enums.TicketScope;
import com.tickethub.security.AuthenticatedUser;

public interface TicketService {

    /** Crea un folio y lo manda a la bandeja de un Liberador (si hay uno disponible). */
    TicketResponse create(CreateTicketRequest request, AuthenticatedUser actor);

    /**
     * Una lista de folios, del más nuevo al más viejo. 403 si el rol de quien pregunta no puede ver esa lista
     * (la bandeja es del Liberador, los pendientes del agente y "todos" del Administrador).
     */
    PageResponse<TicketSummary> list(TicketScope scope, int page, int size, AuthenticatedUser actor);

    /** El detalle de un folio; 404 si no existe o si quien pregunta no tiene permiso de verlo. */
    TicketResponse getById(Long id, AuthenticatedUser actor);
}
