package com.tickethub.controller;

import com.tickethub.constants.ApiPaths;
import com.tickethub.dto.response.DashboardResponse;
import com.tickethub.security.AuthenticatedUser;
import com.tickethub.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.DASHBOARD)
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /** El tablero de quien pregunta: cuenta solo los folios que esa persona puede ver. */
    @GetMapping
    public DashboardResponse get(@AuthenticationPrincipal AuthenticatedUser actor) {
        return dashboardService.get(actor);
    }
}
