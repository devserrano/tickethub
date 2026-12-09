package com.tickethub.service;

import com.tickethub.entity.BpmInstanceTracker;
import com.tickethub.entity.Folio;
import com.tickethub.enums.TicketStatus;
import com.tickethub.repository.BpmInstanceTrackerRepository;
import com.tickethub.util.Times;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

// cambia el estatus y guarda el historial
@Component
@RequiredArgsConstructor
public class TicketWorkflow {

    private final BpmInstanceTrackerRepository trackerRepository;

    public void open(Folio folio, TicketStatus status, Long assignedId, Long actorId, String action) {
        trackerRepository.save(newStep(folio, status, assignedId, actorId, action, Times.now()));
    }

    public void moveTo(Folio folio, TicketStatus status, Long assignedId, Long actorId, String action) {
        Instant now = Times.now();
        BpmInstanceTracker current = trackerRepository.findByIdBpmManagerAndActivoTrue(folio.getIdBpmManager())
                .orElseThrow(() -> new IllegalStateException("El folio " + folio.getId() + " no tiene paso activo"));
        current.setActivo(false);
        current.setTerminaEn(now);
        trackerRepository.saveAndFlush(current);

        trackerRepository.save(newStep(folio, status, assignedId, actorId, action, now));
        folio.setIdEstatus((short) status.getId());
    }

    private BpmInstanceTracker newStep(Folio folio, TicketStatus status, Long assignedId, Long actorId,
                                       String action, Instant now) {
        BpmInstanceTracker step = new BpmInstanceTracker();
        step.setIdBpmManager(folio.getIdBpmManager());
        step.setIdFlujo(folio.getIdFlujo());
        step.setIdEstatus((short) status.getId());
        step.setIdUsuarioAsignado(assignedId);
        step.setIdUsuarioActor(actorId);
        step.setAccionEntrada(action);
        step.setActivo(true);
        step.setIniciaEn(now);
        return step;
    }
}
