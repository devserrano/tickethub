package com.tickethub.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank(message = "Escribe tu contraseña actual")
        String currentPassword,

        // BCrypt solo lee los primeros 72 bytes, por eso ese es el máximo
        @NotBlank(message = "La contraseña nueva es obligatoria")
        @Size(min = 8, max = 72, message = "La contraseña nueva debe tener entre 8 y 72 caracteres")
        String newPassword) {
}
