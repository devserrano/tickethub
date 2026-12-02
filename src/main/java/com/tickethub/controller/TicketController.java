package com.tickethub.controller;

import com.tickethub.constants.ApiPaths;
import com.tickethub.dto.request.CreateTicketRequest;
import com.tickethub.dto.response.PageResponse;
import com.tickethub.dto.response.TicketResponse;
import com.tickethub.dto.response.TicketSummary;
import com.tickethub.security.AuthenticatedUser;
import com.tickethub.service.TicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.TICKETS)
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    /** Cualquier rol con sesión puede crear un folio (ROL-05). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse create(@Valid @RequestBody CreateTicketRequest request,
                                 @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.create(request, actor);
    }

    /** Mis folios: los que yo creé. */
    @GetMapping("/mine")
    public PageResponse<TicketSummary> mine(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size,
                                            @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.mine(page, size, actor);
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.getById(id, actor);
    }
}
