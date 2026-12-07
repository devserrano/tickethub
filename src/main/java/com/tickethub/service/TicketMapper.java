package com.tickethub.service;

import com.tickethub.dto.response.TicketResponse;
import com.tickethub.dto.response.TicketStep;
import com.tickethub.entity.BpmInstanceTracker;
import com.tickethub.entity.Categoria;
import com.tickethub.entity.Estatus;
import com.tickethub.entity.Folio;
import com.tickethub.entity.FolioDetalle;
import com.tickethub.entity.Prioridad;
import com.tickethub.entity.User;
import com.tickethub.enums.Role;
import com.tickethub.enums.TicketAction;
import com.tickethub.repository.BpmInstanceTrackerRepository;
import com.tickethub.repository.CategoriaRepository;
import com.tickethub.repository.EstatusRepository;
import com.tickethub.repository.PrioridadRepository;
import com.tickethub.repository.UserRepository;
import com.tickethub.security.AuthenticatedUser;
import com.tickethub.util.Folios;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Arma lo que la API muestra de un folio, según quién lo pide. */
@Component
@RequiredArgsConstructor
public class TicketMapper {

    private final EstatusRepository estatusRepository;
    private final CategoriaRepository categoriaRepository;
    private final PrioridadRepository prioridadRepository;
    private final UserRepository userRepository;
    private final BpmInstanceTrackerRepository trackerRepository;
    private final AttachmentStore attachmentStore;

    public TicketResponse toResponse(Folio folio, FolioDetalle detalle, AuthenticatedUser viewer) {
        Estatus estatus = estatusRepository.findById(folio.getIdEstatus()).orElseThrow();
        String categoria = categoriaRepository.findById(detalle.getIdCategoria()).map(Categoria::getNombre).orElse(null);
        String prioridad = detalle.getIdPrioridad() == null ? null
                : prioridadRepository.findById(detalle.getIdPrioridad()).map(Prioridad::getClave).orElse(null);

        // Quién atiende el folio es información del personal: quien solo es solicitante no la ve
        boolean staff = viewer.getRol() != Role.SOLICITANTE;
        List<String> acciones = TicketPolicy.available(folio, detalle, viewer).stream().map(TicketAction::name).toList();

        return new TicketResponse(folio.getId(), Folios.formato(folio.getId()), folio.getTitulo(),
                detalle.getDescripcion(), detalle.getIdCategoria(), categoria, folio.getIdCreador(), prioridad, estatus.getId(), estatus.getNombre(),
                estatus.getEtiquetaSolicitante(), estatus.getDescripcion(), numberOf(folio.getIdCreador()),
                staff ? numberOf(detalle.getIdRevisor()) : null, staff ? numberOf(detalle.getIdAgente()) : null,
                detalle.getSolucion(), detalle.getMotivoRechazo(), detalle.getMotivoCancelacion(),
                detalle.getLimiteRespuestaEn(), detalle.getLimiteResolucionEn(), folio.getCreadoEn(),
                folio.getActualizadoEn(), acciones, history(folio, staff),
                attachmentStore.list(folio.getId(), staff, viewer.getId()));
    }

    /** El recorrido del folio. Los nombres de quién hizo cada paso son del personal (HIS-04). */
    private List<TicketStep> history(Folio folio, boolean staff) {
        List<BpmInstanceTracker> steps = trackerRepository.findByIdBpmManagerOrderByIdAsc(folio.getIdBpmManager());
        Map<Short, Estatus> estatus = estatusRepository.findAll().stream()
                .collect(Collectors.toMap(Estatus::getId, Function.identity()));
        Map<Long, User> users = staff
                ? userRepository.findAllById(steps.stream().map(BpmInstanceTracker::getIdUsuarioActor).distinct().toList())
                        .stream().collect(Collectors.toMap(User::getId, Function.identity()))
                : Map.of();
        return steps.stream().map(step -> {
            Estatus e = estatus.get(step.getIdEstatus());
            User actor = users.get(step.getIdUsuarioActor());
            return new TicketStep(e.getNombre(), e.getEtiquetaSolicitante(), step.getAccionEntrada(),
                    actor == null ? null : actor.getNombres() + " " + actor.getApellidoPaterno(),
                    step.getIniciaEn(), step.getTerminaEn(), step.isActivo());
        }).toList();
    }

    private String numberOf(Long userId) {
        return userId == null ? null : userRepository.findById(userId).map(User::getNumeroUsuario).orElse(null);
    }
}
