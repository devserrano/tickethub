package com.tickethub.security;

import com.tickethub.entity.User;
import com.tickethub.enums.Role;
import java.util.Collection;
import java.util.List;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Getter
public class AuthenticatedUser implements UserDetails {

    private final Long id;
    private final String numeroUsuario;
    private final String nombres;
    private final String apellidoPaterno;
    private final String apellidoMaterno;
    private final String email;
    private final String passwordHash;
    private final Role rol;
    private final boolean bloqueado;

    public AuthenticatedUser(Long id, String numeroUsuario, String nombres, String apellidoPaterno,
                             String apellidoMaterno, String email, String passwordHash, Role rol, boolean bloqueado) {
        this.id = id;
        this.numeroUsuario = numeroUsuario;
        this.nombres = nombres;
        this.apellidoPaterno = apellidoPaterno;
        this.apellidoMaterno = apellidoMaterno;
        this.email = email;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.bloqueado = bloqueado;
    }

    public static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(user.getId(), user.getNumeroUsuario(), user.getNombres(),
                user.getApellidoPaterno(), user.getApellidoMaterno(), user.getEmail(),
                user.getPassHash(), user.getRol(), user.isBloqueado());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return !bloqueado;
    }
}
