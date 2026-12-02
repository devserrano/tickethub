package com.tickethub.repository;

import com.tickethub.entity.TokenRecuperacion;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TokenRecuperacionRepository extends JpaRepository<TokenRecuperacion, Long> {

    Optional<TokenRecuperacion> findByTokenHash(String tokenHash);

    /** Deja sin efecto los enlaces anteriores de un usuario: así solo hay un enlace vivo a la vez. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update TokenRecuperacion t set t.usadoEn = :now where t.idUsuario = :idUsuario and t.usadoEn is null")
    int markAllUsed(@Param("idUsuario") Long idUsuario, @Param("now") Instant now);
}
