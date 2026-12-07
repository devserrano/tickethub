package com.tickethub.entity;

import com.tickethub.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/**
 * Una fila de la tabla `usuarios`. Los atributos se llaman igual que las columnas (camelCase),
 * por eso casi no hace falta @Column. Los datos del bloqueo vigente viven aquí (BLO-03); el historial,
 * en la bitácora administrativa.
 */
@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // MySQL genera el id (AUTO_INCREMENT)
    @Column(name = "idUsuario")
    private Long id;

    /** 4000 + id. Se asigna después de guardar, con un valor temporal único mientras tanto (R5). */
    @Column(nullable = false, unique = true, length = 20)
    private String numeroUsuario;

    @Column(nullable = false, length = 80)
    private String nombres;

    @Column(nullable = false, length = 50)
    private String apellidoPaterno;

    @Column(length = 50)
    private String apellidoMaterno;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 20)
    private String telefono;

    @Column(nullable = false)
    private String passHash; // nunca la contraseña en claro, solo el hash BCrypt

    @Enumerated(EnumType.STRING) // guarda "ADMINISTRADOR", no el número 3
    @JdbcTypeCode(SqlTypes.VARCHAR) // la columna es VARCHAR, no un ENUM nativo de MySQL
    @Column(nullable = false, length = 20)
    private Role rol;

    @Builder.Default
    @Column(nullable = false)
    private boolean bloqueado = false;

    @Column(length = 10)
    private String tipoBloqueo; // BLOQUEO o BAJA

    @Column(length = 500)
    private String motivoBloqueo;

    private Instant bloqueadoEn;

    private Long idAdministradorBloqueo;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant actualizadoEn;
}
