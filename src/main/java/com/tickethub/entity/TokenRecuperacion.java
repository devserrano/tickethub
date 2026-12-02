package com.tickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Un enlace de "olvidé mi contraseña" (tabla `tokensRecuperacion`). Se guarda solo el HASH del token: el token real
 * viaja únicamente en el correo, así que quien vea la base no puede usar los enlaces (AUT-08).
 * "Vigente" no se guarda: es `usadoEn` vacío y `venceEn` en el futuro.
 */
@Entity
@Table(name = "tokensRecuperacion")
@Getter
@Setter
@NoArgsConstructor
public class TokenRecuperacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idToken")
    private Long id;

    @Column(nullable = false)
    private Long idUsuario;

    @Column(nullable = false, length = 64, columnDefinition = "char(64)")
    private String tokenHash;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn;

    @Column(nullable = false, updatable = false)
    private Instant venceEn;

    private Instant usadoEn;

    public boolean isVigente(Instant now) {
        return usadoEn == null && venceEn.isAfter(now);
    }
}
