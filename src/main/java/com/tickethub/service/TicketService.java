package com.tickethub.service;

import com.tickethub.dto.request.CreateTicketRequest;
import com.tickethub.dto.response.PageResponse;
import com.tickethub.dto.response.TicketResponse;
import com.tickethub.dto.response.TicketSummary;
import com.tickethub.enums.TicketScope;
import com.tickethub.security.AuthenticatedUser;

public interface TicketService {

    TicketResponse create(CreateTicketRequest request, AuthenticatedUser actor);

    PageResponse<TicketSummary> list(TicketScope scope, int page, int size, AuthenticatedUser actor);

    TicketResponse getById(Long id, AuthenticatedUser actor);
}
