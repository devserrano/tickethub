package com.tickethub.service;

import com.tickethub.dto.request.TicketActionRequest;
import com.tickethub.dto.response.TicketResponse;
import com.tickethub.security.AuthenticatedUser;

public interface TicketActionService {

    TicketResponse perform(Long id, TicketActionRequest request, AuthenticatedUser actor);
}
