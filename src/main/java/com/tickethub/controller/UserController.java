package com.tickethub.controller;

import com.tickethub.constants.ApiPaths;
import com.tickethub.dto.request.ChangePasswordRequest;
import com.tickethub.dto.response.AgentOption;
import com.tickethub.dto.response.UserResponse;
import com.tickethub.service.AgentDirectory;
import com.tickethub.security.AuthenticatedUser;
import com.tickethub.service.UserService;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.USERS)
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final AgentDirectory agentDirectory;

    /** Quién soy según mi token. El front lo usa al abrir la app para saber si la sesión sigue viva. */
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return userService.getById(principal.getId());
    }

    /** Cambiar mi propia contraseña. Pide la actual. */
    @PostMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request,
                               @AuthenticationPrincipal AuthenticatedUser principal) {
        userService.changePassword(principal.getId(), request);
    }

    /**
     * Los agentes a los que se puede asignar un folio (el selector del Liberador). `excluding` es el creador del
     * folio: nadie se asigna su propio folio (ROL-14). Solo Liberador y Administrador.
     */
    @GetMapping("/agents")
    @PreAuthorize("hasAnyRole('LIBERADOR', 'ADMINISTRADOR')")
    public List<AgentOption> agents(@RequestParam(defaultValue = "0") long excluding) {
        return agentDirectory.available(excluding);
    }
}
