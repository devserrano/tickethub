package com.tickethub.service;

import com.tickethub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** El usuario técnico `sistema`, que firma las acciones automáticas en el trackeo (HIS-03). Nace bloqueado: nadie inicia sesión con él. */
@Component
@RequiredArgsConstructor
public class SystemUser {

    public static final String EMAIL = "sistema@tickethub.local";

    private final UserRepository userRepository;

    public Long id() {
        return userRepository.findByEmail(EMAIL)
                .orElseThrow(() -> new IllegalStateException("Falta el usuario técnico " + EMAIL))
                .getId();
    }
}
