package com.tickethub.service.impl;

import com.tickethub.dto.request.TicketActionRequest;
import com.tickethub.dto.response.TicketResponse;
import com.tickethub.email.TicketMailer;
import com.tickethub.entity.BpmInstanceTracker;
import com.tickethub.entity.Categoria;
import com.tickethub.entity.Estatus;
import com.tickethub.entity.Folio;
import com.tickethub.entity.FolioDetalle;
import com.tickethub.entity.User;
import com.tickethub.enums.TicketStatus;
import com.tickethub.exception.ConflictException;
import com.tickethub.exception.InvalidFieldException;
import com.tickethub.exception.ResourceNotFoundException;
import com.tickethub.repository.BpmInstanceTrackerRepository;
import com.tickethub.repository.CategoriaRepository;
import com.tickethub.repository.EstatusRepository;
import com.tickethub.repository.FolioDetalleRepository;
import com.tickethub.repository.FolioRepository;
import com.tickethub.repository.UserRepository;
import com.tickethub.security.AuthenticatedUser;
import com.tickethub.service.AgentDirectory;
import com.tickethub.service.ReviewerAssigner;
import com.tickethub.service.SystemUser;
import com.tickethub.service.TicketAccess;
import com.tickethub.service.TicketActionService;
import com.tickethub.service.TicketMapper;
import com.tickethub.service.TicketPolicy;
import com.tickethub.service.TicketWorkflow;
import com.tickethub.util.Folios;
import com.tickethub.util.Times;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TicketActionServiceImpl implements TicketActionService {

    private final FolioRepository folioRepository;
    private final FolioDetalleRepository detalleRepository;
    private final CategoriaRepository categoriaRepository;
    private final EstatusRepository estatusRepository;
    private final UserRepository userRepository;
    private final BpmInstanceTrackerRepository trackerRepository;
    private final TicketWorkflow workflow;
    private final ReviewerAssigner reviewerAssigner;
    private final AgentDirectory agentDirectory;
    private final SystemUser systemUser;
    private final TicketMailer mailer;
    private final TicketMapper mapper;

    /**
     * Todo en una transacción: el cambio de estatus, el trackeo y el detalle se guardan juntos o no se guarda nada.
     * READ_COMMITTED porque corregir un folio vuelve a repartirlo entre Liberadores (ver ReviewerAssigner).
     */
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TicketResponse perform(Long id, TicketActionRequest request, AuthenticatedUser actor) {
        Folio folio = folioRepository.findById(id).orElseThrow(TicketActionServiceImpl::notFound);
        FolioDetalle detalle = detalleRepository.findById(id).orElseThrow(TicketActionServiceImpl::notFound);
        if (!TicketAccess.canView(folio, detalle, actor)) {
            throw notFound(); // un folio ajeno responde como si no existiera (ROL-10)
        }

        // Primero "¿te toca a ti?" (403) y luego "¿es el momento?" (409)
        if (!TicketPolicy.actorAllows(request.action(), folio, detalle, actor)) {
            throw new AccessDeniedException("No tienes permiso para realizar esta acción sobre este folio.");
        }
        if (!TicketPolicy.statusAllows(request.action(), folio)) {
            Estatus actual = estatusRepository.findById(folio.getIdEstatus()).orElseThrow();
            throw new ConflictException("El folio está en «" + actual.getNombre() + "» y no admite esta acción.");
        }

        User owner = userRepository.findById(folio.getIdCreador()).orElseThrow();
        switch (request.action()) {
            case RELEASE -> release(folio, detalle, request, actor, owner);
            case REJECT -> reject(folio, detalle, request, actor, owner);
            case CANCEL_REVIEW -> cancel(folio, detalle, request, actor, owner);
            case RESUBMIT -> resubmit(folio, detalle, request, owner);
            case RESOLVE -> resolve(folio, detalle, request, actor, owner);
            case CONFIRM -> workflow.moveTo(folio, TicketStatus.CERRADO, null, actor.getId(), "CONFIRM");
        }
        detalleRepository.save(detalle);
        return mapper.toResponse(folio, detalle, actor);
    }

    /** REV-05: el Liberador asigna un agente. El SLA de respuesta se cumple en este momento (SLA-04). */
    private void release(Folio folio, FolioDetalle detalle, TicketActionRequest request, AuthenticatedUser actor, User owner) {
        if (request.agentId() == null) {
            throw new InvalidFieldException("agentId", "Elige al agente que atenderá el folio");
        }
        // El agente debe estar disponible y no ser quien creó el folio (ROL-14)
        if (!agentDirectory.isAvailable(request.agentId(), folio.getIdCreador())) {
            throw new InvalidFieldException("agentId", "Ese agente no está disponible para este folio");
        }
        User agent = userRepository.findById(request.agentId()).orElseThrow();
        detalle.setIdAgente(agent.getId());
        detalle.setPrimeraRespuestaEn(Times.now());
        workflow.moveTo(folio, TicketStatus.EN_PROCESO, agent.getId(), actor.getId(), "RELEASE");

        String number = Folios.formato(folio.getId());
        mailer.assignedToAgent(agent, number, folio.getTitulo());
        mailer.assignedToOwner(owner, number, folio.getTitulo(), agent.getNombres() + " " + agent.getApellidoPaterno());
    }

    /** REV-06: el Liberador rechaza con motivo; el folio vuelve al dueño para que lo corrija. */
    private void reject(Folio folio, FolioDetalle detalle, TicketActionRequest request, AuthenticatedUser actor, User owner) {
        String reason = requiredText(request.reason(), "reason", "Escribe el motivo", 500);
        detalle.setMotivoRechazo(reason);
        workflow.moveTo(folio, TicketStatus.RECHAZADO, owner.getId(), actor.getId(), "REJECT");
        mailer.rejected(owner, Folios.formato(folio.getId()), folio.getTitulo(), reason);
    }

    private void cancel(Folio folio, FolioDetalle detalle, TicketActionRequest request, AuthenticatedUser actor, User owner) {
        String reason = requiredText(request.reason(), "reason", "Escribe el motivo", 500);
        detalle.setMotivoCancelacion(reason);
        workflow.moveTo(folio, TicketStatus.CANCELADO, null, actor.getId(), "CANCEL_REVIEW");
        mailer.cancelled(owner, Folios.formato(folio.getId()), folio.getTitulo(), reason);
    }

    /**
     * El dueño corrige solo lo que manda y reenvía (TIC-03). Vuelve al mismo Liberador si sigue disponible; si no,
     * se reparte de nuevo. El tiempo que estuvo en 102 no cuenta para el SLA: las fechas límite se recorren (SLA-05).
     */
    private void resubmit(Folio folio, FolioDetalle detalle, TicketActionRequest request, User owner) {
        if (request.titulo() != null) {
            folio.setTitulo(requiredText(request.titulo(), "titulo", "El título no puede quedar vacío", 120));
        }
        if (request.descripcion() != null) {
            detalle.setDescripcion(requiredText(request.descripcion(), "descripcion", "La descripción no puede quedar vacía", 5000));
        }
        if (request.idCategoria() != null) {
            Categoria categoria = categoriaRepository.findById(request.idCategoria()).filter(Categoria::isActiva)
                    .orElseThrow(() -> new InvalidFieldException("idCategoria", "La categoría no existe o está inactiva"));
            detalle.setIdCategoria(categoria.getId());
        }

        BpmInstanceTracker pausedStep = trackerRepository.findByIdBpmManagerAndActivoTrue(folio.getIdBpmManager())
                .orElseThrow(() -> new IllegalStateException("El folio " + folio.getId() + " no tiene paso activo"));
        Duration pause = Duration.between(pausedStep.getIniciaEn(), Times.now());
        if (detalle.getLimiteRespuestaEn() != null) {
            detalle.setLimiteRespuestaEn(detalle.getLimiteRespuestaEn().plus(pause));
        }
        if (detalle.getLimiteResolucionEn() != null) {
            detalle.setLimiteResolucionEn(detalle.getLimiteResolucionEn().plus(pause));
        }
        detalle.setMotivoRechazo(null);

        workflow.moveTo(folio, TicketStatus.ENVIADO, null, owner.getId(), "RESUBMIT");
        Long reviewerId = detalle.getIdRevisor();
        if (reviewerId == null || !reviewerAssigner.isAvailable(reviewerId, owner.getId())) {
            reviewerId = reviewerAssigner.pick(owner.getId()).orElse(null);
        }
        if (reviewerId != null) {
            workflow.moveTo(folio, TicketStatus.EN_LIBERACION, reviewerId, systemUser.id(), "ASSIGN_REVIEWER");
            detalle.setIdRevisor(reviewerId);
            userRepository.findById(reviewerId).ifPresent(reviewer ->
                    mailer.backInInbox(reviewer, Folios.formato(folio.getId()), folio.getTitulo()));
        }
    }

    /** El agente da la solución. El SLA de resolución se cumple en este momento (SLA-04). */
    private void resolve(Folio folio, FolioDetalle detalle, TicketActionRequest request, AuthenticatedUser actor, User owner) {
        String solution = requiredText(request.solution(), "solution", "Escribe la solución", 2000);
        Instant now = Times.now();
        detalle.setSolucion(solution);
        detalle.setResueltoEn(now);
        workflow.moveTo(folio, TicketStatus.RESUELTO, owner.getId(), actor.getId(), "RESOLVE");
        mailer.resolved(owner, Folios.formato(folio.getId()), folio.getTitulo(), solution);
    }

    /** Texto obligatorio: no vacío ni solo espacios, y dentro del máximo. Devuelve el texto ya sin espacios sobrantes. */
    private static String requiredText(String value, String field, String emptyMessage, int max) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            throw new InvalidFieldException(field, emptyMessage);
        }
        if (text.length() > max) {
            throw new InvalidFieldException(field, "Admite máximo " + max + " caracteres");
        }
        return text;
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Folio no encontrado");
    }
}
