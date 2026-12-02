package com.tickethub.repository;

import com.tickethub.entity.Prioridad;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrioridadRepository extends JpaRepository<Prioridad, Short> {

    Optional<Prioridad> findByClave(String clave);
}
