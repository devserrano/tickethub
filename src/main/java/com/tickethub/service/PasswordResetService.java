package com.tickethub.service;

import com.tickethub.dto.request.ForgotPasswordRequest;
import com.tickethub.dto.request.ResetPasswordRequest;

public interface PasswordResetService {

    void requestReset(ForgotPasswordRequest request);

    void reset(ResetPasswordRequest request);
}
