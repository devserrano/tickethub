package com.tickethub.service;

import com.tickethub.dto.request.ForgotPasswordRequest;
import com.tickethub.dto.request.ResetPasswordRequest;

public interface PasswordResetService {

    /** Manda el correo con el enlace si la cuenta existe y no está bloqueada. No revela si el correo existe (AUT-08). */
    void requestReset(ForgotPasswordRequest request);

    /** Cambia la contraseña con un enlace vigente y lo gasta. 400 si el enlace venció, ya se usó o no existe. */
    void reset(ResetPasswordRequest request);
}
