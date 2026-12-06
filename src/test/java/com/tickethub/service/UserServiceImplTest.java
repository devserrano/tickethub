package com.tickethub.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.tickethub.dto.request.ChangePasswordRequest;
import com.tickethub.entity.User;
import com.tickethub.exception.InvalidFieldException;
import com.tickethub.mapper.UserMapper;
import com.tickethub.repository.UserRepository;
import com.tickethub.service.impl.UserServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class UserServiceImplTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final UserRepository repository = mock(UserRepository.class);
    private UserServiceImpl service;
    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id(7L).passHash(encoder.encode("claveActual1")).build();
        when(repository.findById(7L)).thenReturn(Optional.of(user));
        service = new UserServiceImpl(repository, new UserMapper(), encoder);
    }

    @Test
    @DisplayName("con la contraseña actual correcta, la cambia por la nueva")
    void changesPassword() {
        service.changePassword(7L, new ChangePasswordRequest("claveActual1", "claveNueva22"));

        assertThat(encoder.matches("claveNueva22", user.getPassHash())).isTrue();
        assertThat(encoder.matches("claveActual1", user.getPassHash())).isFalse();
    }

    @Test
    @DisplayName("con la contraseña actual equivocada no cambia nada")
    void rejectsWrongCurrentPassword() {
        String before = user.getPassHash();

        assertThatThrownBy(() -> service.changePassword(7L, new ChangePasswordRequest("equivocada", "claveNueva22")))
                .isInstanceOf(InvalidFieldException.class).hasMessageContaining("actual");
        assertThat(user.getPassHash()).isEqualTo(before);
    }

    @Test
    @DisplayName("la nueva no puede ser igual a la actual")
    void rejectsSamePassword() {
        assertThatThrownBy(() -> service.changePassword(7L, new ChangePasswordRequest("claveActual1", "claveActual1")))
                .isInstanceOf(InvalidFieldException.class).hasMessageContaining("distinta");
    }
}
