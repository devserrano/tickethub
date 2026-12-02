package com.tickethub.service.impl;

import com.tickethub.dto.request.CreateTicketRequest;
import com.tickethub.dto.response.PageResponse;
import com.tickethub.dto.response.TicketResponse;
import com.tickethub.dto.response.TicketSummary;
import com.tickethub.email.EmailMessage;
import com.tickethub.email.EmailService;
import com.tickethub.entity.BpmManager;
import com.tickethub.entity.Categoria;
import com.tickethub.entity.Estatus;
import com.tickethub.entity.Folio;
import com.tickethub.entity.FolioDetalle;
import com.tickethub.entity.Prioridad;
import com.tickethub.entity.User;
import com.tickethub.enums.Role;
import com.tickethub.enums.TicketStatus;
import com.tickethub.exception.InvalidFieldException;
import com.tickethub.exception.ResourceNotFoundException;
import com.tickethub.repository.BpmManagerRepository;
import com.tickethub.repository.CategoriaRepository;
import com.tickethub.repository.EstatusRepository;
import com.tickethub.repository.FolioDetalleRepository;
import com.tickethub.repository.FolioRepository;
import com.tickethub.repository.PrioridadRepository;
import com.tickethub.repository.UserRepository;
import com.tickethub.security.AuthenticatedUser;
import com.tickethub.service.ReviewerAssigner;
import com.tickethub.service.TicketAccess;
import com.tickethub.service.TicketService;
import com.tickethub.service.TicketWorkflow;
import com.tickethub.util.Folios;
import com.tickethub.util.Times;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService {

    private static final short FLUJO_SOLICITUD_TICKET = 1;
    private static final int MAX_PAGE_SIZE = 50;
    private static final String SYSTEM_EMAIL = "sistema@tickethub.local";
    /** Sin Gemini (todavía), toda prioridad nace MEDIA (GEM-02) y se marca como "por omisión". */
    private static final String DEFAULT_PRIORITY = "MEDIA";

    private final CategoriaRepository categoriaRepository;
    private final PrioridadRepository prioridadRepository;
    private final EstatusRepository estatusRepository;
    private final BpmManagerRepository managerRepository;
    private final FolioRepository folioRepository;
    private final FolioDetalleRepository detalleRepository;
    private final UserRepository userRepository;
    private final TicketWorkflow workflow;
    private final ReviewerAssigner reviewerAssigner;
    private final EmailService emailService;

    /**
     * READ_COMMITTED: el reparto de Liberadores cuenta folios que otras transacciones acaban de guardar (REV-02).
     * Todo es una sola transacción: si algo falla a la mitad no queda un folio a medias.
     */
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TicketResponse create(CreateTicketRequest request, AuthenticatedUser actor) {
        Categoria categoria = categoriaRepository.findById(request.idCategoria())
                .filter(Categoria::isActiva)
                .orElseThrow(() -> new InvalidFieldException("idCategoria", "La categoría no existe o está inactiva"));
        Prioridad prioridad = prioridadRepository.findByClave(DEFAULT_PRIORITY)
                .orElseThrow(() -> new IllegalStateException("Falta la prioridad " + DEFAULT_PRIORITY + " en el catálogo"));
        User system = userRepository.findByEmail(SYSTEM_EMAIL)
                .orElseThrow(() -> new IllegalStateException("Falta el usuario técnico " + SYSTEM_EMAIL));
        Instant now = Times.now();

        BpmManager manager = new BpmManager();
        manager.setIdFlujo(FLUJO_SOLICITUD_TICKET);
        manager.setCreadoEn(now);
        manager = managerRepository.save(manager);

        Folio folio = new Folio();
        folio.setIdFlujo(FLUJO_SOLICITUD_TICKET);
        folio.setIdEstatus((short) TicketStatus.ENVIADO.getId()); // 101: el folio existe y tiene número
        folio.setTitulo(request.titulo());
        folio.setIdCreador(actor.getId());
        folio.setIdBpmManager(manager.getId());
        folio = folioRepository.save(folio);

        FolioDetalle detalle = new FolioDetalle();
        detalle.setIdFolio(folio.getId());
        detalle.setDescripcion(request.descripcion());
        detalle.setIdCategoria(categoria.getId());
        detalle.setIdPrioridad(prioridad.getId());
        detalle.setOrigenPrioridad("OMISION");
        detalle.setLimiteRespuestaEn(now.plus(prioridad.getHorasRespuesta(), ChronoUnit.HOURS));
        detalle.setLimiteResolucionEn(now.plus(prioridad.getHorasResolucion(), ChronoUnit.HOURS));

        workflow.open(folio, TicketStatus.ENVIADO, null, actor.getId(), "CREATE");

        // Reparto (TIC-07): del 101 pasa solo al 103 con el Liberador elegido. Si no hay ninguno, se queda en 101 (REV-03)
        Long reviewerId = reviewerAssigner.pick(actor.getId()).orElse(null);
        if (reviewerId != null) {
            workflow.moveTo(folio, TicketStatus.EN_LIBERACION, reviewerId, system.getId(), "ASSIGN_REVIEWER");
            detalle.setIdRevisor(reviewerId);
        }
        detalle = detalleRepository.save(detalle);

        sendCreatedEmails(folio, detalle, categoria, actor);
        return toResponse(folio, detalle, actor);
    }

    /**
     * Correos de la creación (COR-04 y COR-05). Solo se ponen en cola: salen cuando esta transacción se guarda y en
     * segundo plano, así que un correo caído no deshace el folio (COR-01).
     */
    private void sendCreatedEmails(Folio folio, FolioDetalle detalle, Categoria categoria, AuthenticatedUser creator) {
        String folioNumber = Folios.formato(folio.getId());
        Estatus estatus = estatusRepository.findById(folio.getIdEstatus()).orElseThrow();

        emailService.queue(new EmailMessage(creator.getEmail(), "Tu folio " + folioNumber + " fue creado",
                "ticket-created", Map.of("nombre", creator.getNombres(), "folio", folioNumber,
                "titulo", folio.getTitulo(), "categoria", categoria.getNombre(),
                "estado", estatus.getEtiquetaSolicitante())));

        if (detalle.getIdRevisor() != null) {
            userRepository.findById(detalle.getIdRevisor()).filter(reviewer -> !reviewer.isBloqueado()).ifPresent(reviewer ->
                    emailService.queue(new EmailMessage(reviewer.getEmail(), "Te llegó el folio " + folioNumber,
                            "ticket-in-inbox", Map.of("nombre", reviewer.getNombres(), "folio", folioNumber,
                            "titulo", folio.getTitulo(), "categoria", categoria.getNombre(),
                            "creador", creator.getNombres() + " " + creator.getApellidoPaterno()))));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TicketSummary> mine(int page, int size, AuthenticatedUser actor) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageResponse.from(folioRepository.findSummariesByCreator(actor.getId(), PageRequest.of(safePage, safeSize)));
    }

    @Override
    @Transactional(readOnly = true)
    public TicketResponse getById(Long id, AuthenticatedUser actor) {
        Folio folio = folioRepository.findById(id).orElseThrow(TicketServiceImpl::notFound);
        FolioDetalle detalle = detalleRepository.findById(id).orElseThrow(TicketServiceImpl::notFound);
        if (!TicketAccess.canView(folio, detalle, actor)) {
            throw notFound(); // mismo error que si no existiera (ROL-10)
        }
        return toResponse(folio, detalle, actor);
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Folio no encontrado");
    }

    private TicketResponse toResponse(Folio folio, FolioDetalle detalle, AuthenticatedUser viewer) {
        Estatus estatus = estatusRepository.findById(folio.getIdEstatus()).orElseThrow();
        String categoria = categoriaRepository.findById(detalle.getIdCategoria()).map(Categoria::getNombre).orElse(null);
        String prioridad = detalle.getIdPrioridad() == null ? null
                : prioridadRepository.findById(detalle.getIdPrioridad()).map(Prioridad::getClave).orElse(null);

        // Quién atiende el folio es información del personal: quien solo es solicitante no la ve
        boolean staff = viewer.getRol() != Role.SOLICITANTE;
        return new TicketResponse(folio.getId(), Folios.formato(folio.getId()), folio.getTitulo(),
                detalle.getDescripcion(), categoria, prioridad, estatus.getId(), estatus.getNombre(),
                estatus.getEtiquetaSolicitante(), estatus.getDescripcion(), numberOf(folio.getIdCreador()),
                staff ? numberOf(detalle.getIdRevisor()) : null, staff ? numberOf(detalle.getIdAgente()) : null,
                detalle.getSolucion(), detalle.getLimiteRespuestaEn(), detalle.getLimiteResolucionEn(),
                folio.getCreadoEn(), folio.getActualizadoEn());
    }

    private String numberOf(Long userId) {
        return userId == null ? null : userRepository.findById(userId).map(User::getNumeroUsuario).orElse(null);
    }
}
