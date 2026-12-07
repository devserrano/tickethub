package com.tickethub.service.impl;

import com.tickethub.dto.request.ChangePasswordRequest;
import com.tickethub.dto.response.UserResponse;
import com.tickethub.entity.User;
import com.tickethub.exception.InvalidFieldException;
import com.tickethub.exception.ResourceNotFoundException;
import com.tickethub.mapper.UserMapper;
import com.tickethub.repository.UserRepository;
import com.tickethub.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserResponse getById(Long id) {
        return userRepository.findById(id)
                .map(userMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    @Override
    @Transactional
    public void changePassword(Long id, ChangePasswordRequest request) {
        User user = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        // Se pide la actual aunque ya haya sesión: así, quien encuentre una sesión abierta no puede cambiar la clave
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassHash())) {
            throw new InvalidFieldException("currentPassword", "La contraseña actual no es correcta");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new InvalidFieldException("newPassword", "La contraseña nueva debe ser distinta a la actual");
        }
        user.setPassHash(passwordEncoder.encode(request.newPassword()));
    }
}
