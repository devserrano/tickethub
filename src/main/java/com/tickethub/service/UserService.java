package com.tickethub.service;

import com.tickethub.dto.request.ChangePasswordRequest;
import com.tickethub.dto.response.UserResponse;

public interface UserService {

    UserResponse getById(Long id);

    void changePassword(Long id, ChangePasswordRequest request);
}
