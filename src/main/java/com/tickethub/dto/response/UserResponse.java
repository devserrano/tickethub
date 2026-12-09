package com.tickethub.dto.response;

import com.tickethub.enums.Role;

public record UserResponse(Long id, String numeroUsuario, String nombres, String apellidoPaterno,
                           String apellidoMaterno, String email, Role rol) {
}
