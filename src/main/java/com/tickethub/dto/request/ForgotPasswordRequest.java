package com.tickethub.dto.request;

import com.tickethub.util.Emails;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ForgotPasswordRequest(
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        String email) {

    public ForgotPasswordRequest {
        email = Emails.normalize(email);
    }
}
