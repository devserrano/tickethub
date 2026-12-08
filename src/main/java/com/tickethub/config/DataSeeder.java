package com.tickethub.config;

import com.tickethub.enums.Role;
import com.tickethub.util.NumeroUsuario;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Crea los usuarios semilla al arrancar: el Administrador primero, luego uno por cada rol y al final
 * `sistema` (R6: lo bloquea el Administrador, así que tiene que existir antes). Flyway no lee variables
 * de entorno, por eso esto va aquí y no en un .sql: así la contraseña nunca queda escrita en el repo.
 * Es idempotente: si el correo ya existe no hace nada (no pisa contraseñas cambiadas).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final String ADMIN_EMAIL = "admin@tickethub.local";
    private static final String SYSTEM_EMAIL = "sistema@tickethub.local";

    private final JdbcTemplate jdbc;
    private final SeedProperties seed;

    @Override
    @Transactional
    public void run(String... args) {
        // Encoder propio y no el bean de seguridad: así no dependemos del trabajo de auth y el hash es BCrypt estándar.
        var encoder = new BCryptPasswordEncoder();
        createIfMissing(encoder, ADMIN_EMAIL, "Administrador", "TicketHub", Role.ADMINISTRADOR, seed.adminPassword());
        createIfMissing(encoder, "liberador@tickethub.local", "Liberador", "TicketHub", Role.LIBERADOR, seed.demoPassword());
        createIfMissing(encoder, "agente@tickethub.local", "Agente", "TicketHub", Role.AGENTE, seed.demoPassword());
        createIfMissing(encoder, "usuario@tickethub.local", "Solicitante", "TicketHub", Role.SOLICITANTE, seed.demoPassword());
        createSystemUser();
    }

    private void createIfMissing(BCryptPasswordEncoder encoder, String email, String nombres, String apellidoPaterno,
                                 Role rol, String password) {
        if (exists(email)) {
            return;
        }
        if (!StringUtils.hasText(password)) {
            log.warn("Usuario semilla {} omitido: falta ADMIN_PASSWORD / DEMO_PASSWORD en el .env", email);
            return;
        }
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        jdbc.update("INSERT INTO usuarios (numeroUsuario, nombres, apellidoPaterno, email, passHash, rol, creadoEn, actualizadoEn)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                NumeroUsuario.temporal(), nombres, apellidoPaterno, email, encoder.encode(password), rol.name(), now, now);
        assignNumber(email);
        log.info("Usuario semilla creado: {} ({})", email, rol);
    }

    /**
     * El usuario técnico que firma las acciones automáticas (HIS-03). Nace bloqueado (BLO-07) y con un hash
     * que no es BCrypt válido, así que nadie puede iniciar sesión con él. Lo bloquea el Administrador.
     */
    private void createSystemUser() {
        if (exists(SYSTEM_EMAIL)) {
            return;
        }
        Long adminId = jdbc.query("SELECT idUsuario FROM usuarios WHERE email = ?",
                rs -> rs.next() ? rs.getLong(1) : null, ADMIN_EMAIL);
        if (adminId == null) {
            log.warn("Usuario sistema omitido: todavía no existe el Administrador (falta ADMIN_PASSWORD en el .env)");
            return;
        }
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        jdbc.update("INSERT INTO usuarios (numeroUsuario, nombres, apellidoPaterno, email, passHash, rol, bloqueado,"
                        + " tipoBloqueo, motivoBloqueo, bloqueadoEn, idAdministradorBloqueo, creadoEn, actualizadoEn)"
                        + " VALUES (?, 'Sistema', 'TicketHub', ?, '!', ?, TRUE, 'BLOQUEO',"
                        + " 'Usuario técnico: firma las acciones automáticas', ?, ?, ?, ?)",
                NumeroUsuario.temporal(), SYSTEM_EMAIL, Role.ADMINISTRADOR.name(), now, adminId, now, now);
        assignNumber(SYSTEM_EMAIL);
        log.info("Usuario técnico creado: {}", SYSTEM_EMAIL);
    }

    private boolean exists(String email) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM usuarios WHERE email = ?", Integer.class, email);
        return count != null && count > 0;
    }

    /** Reemplaza el valor temporal por 4000 + id, en la misma transacción. */
    private void assignNumber(String email) {
        jdbc.update("UPDATE usuarios SET numeroUsuario = CAST(4000 + idUsuario AS CHAR) WHERE email = ?", email);
    }
}
