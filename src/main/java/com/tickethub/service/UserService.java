package com.tickethub.service;

import com.tickethub.dto.request.ChangePasswordRequest;
import com.tickethub.dto.response.UserResponse;

public interface UserService {

    UserResponse getById(Long id);

    /** Cambia la contraseña de quien la pide. 400 si la actual no coincide o la nueva es igual a la actual. */
    void changePassword(Long id, ChangePasswordRequest request);
}
