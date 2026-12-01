package com.tickethub.security;

import com.tickethub.entity.User;
import com.tickethub.enums.Role;
import java.util.Collection;
import java.util.List;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * El usuario "tal como lo ve Spring Security". Es un envoltorio de la entidad User:
 * así la seguridad no depende de JPA y el resto de la app puede pedir el id o el rol
 * de quien hace la petición con @AuthenticationPrincipal.
 */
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
        // el prefijo ROLE_ es la convención de Spring: hasRole("ADMINISTRADOR") busca ROLE_ADMINISTRADOR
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

    /** Un usuario bloqueado no puede entrar, ni con un token que todavía no vence (AUT-06, R9). */
    @Override
    public boolean isEnabled() {
        return !bloqueado;
    }
}
