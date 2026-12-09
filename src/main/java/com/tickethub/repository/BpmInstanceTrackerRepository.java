package com.tickethub.repository;

import com.tickethub.entity.BpmInstanceTracker;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BpmInstanceTrackerRepository extends JpaRepository<BpmInstanceTracker, Long> {

    Optional<BpmInstanceTracker> findByIdBpmManagerAndActivoTrue(Long idBpmManager);

    List<BpmInstanceTracker> findByIdBpmManagerOrderByIdAsc(Long idBpmManager);
}
