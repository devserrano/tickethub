package com.tickethub.repository;

import com.tickethub.entity.BpmInstanceTracker;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BpmInstanceTrackerRepository extends JpaRepository<BpmInstanceTracker, Long> {

    /** La fila activa de un folio (la base garantiza que nunca hay más de una). */
    Optional<BpmInstanceTracker> findByIdBpmManagerAndActivoTrue(Long idBpmManager);

    /** Todo el recorrido de un folio, del primer paso al último. */
    List<BpmInstanceTracker> findByIdBpmManagerOrderByIdAsc(Long idBpmManager);
}
