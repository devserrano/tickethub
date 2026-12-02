package com.tickethub.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.tickethub.entity.Folio;
import com.tickethub.entity.FolioDetalle;
import com.tickethub.enums.Role;
import com.tickethub.security.AuthenticatedUser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TicketAccessTest {

    private static final long OWNER = 10L;
    private static final long REVIEWER = 20L;
    private static final long AGENT = 30L;

    private final Folio folio = folioOf(OWNER);
    private final FolioDetalle detalle = detalleWith(REVIEWER, AGENT);

    private static Folio folioOf(long ownerId) {
        Folio f = new Folio();
        f.setIdCreador(ownerId);
        return f;
    }

    private static FolioDetalle detalleWith(Long reviewerId, Long agentId) {
        FolioDetalle d = new FolioDetalle();
        d.setIdRevisor(reviewerId);
        d.setIdAgente(agentId);
        return d;
    }

    private static AuthenticatedUser user(long id, Role rol) {
        return new AuthenticatedUser(id, "40" + id, "Nombre", "Apellido", null, id + "@x.com", "hash", rol, false);
    }

    @Test
    @DisplayName("el dueño ve su folio, sea cual sea su rol")
    void ownerSeesOwnTicket() {
        assertThat(TicketAccess.canView(folio, detalle, user(OWNER, Role.SOLICITANTE))).isTrue();
        assertThat(TicketAccess.canView(folio, detalle, user(OWNER, Role.AGENTE))).isTrue();
    }

    @Test
    @DisplayName("un solicitante NO ve el folio de otro (ROL-06)")
    void requesterCannotSeeOthersTicket() {
        assertThat(TicketAccess.canView(folio, detalle, user(99L, Role.SOLICITANTE))).isFalse();
    }

    @Test
    @DisplayName("el Liberador ve solo los folios de su bandeja (ROL-07)")
    void reviewerSeesOnlyOwnInbox() {
        assertThat(TicketAccess.canView(folio, detalle, user(REVIEWER, Role.LIBERADOR))).isTrue();
        assertThat(TicketAccess.canView(folio, detalle, user(21L, Role.LIBERADOR))).isFalse();
    }

    @Test
    @DisplayName("el agente ve solo los folios que tiene asignados (ROL-08)")
    void agentSeesOnlyAssigned() {
        assertThat(TicketAccess.canView(folio, detalle, user(AGENT, Role.AGENTE))).isTrue();
        assertThat(TicketAccess.canView(folio, detalle, user(31L, Role.AGENTE))).isFalse();
    }

    @Test
    @DisplayName("el Administrador ve todos los folios (ROL-09)")
    void adminSeesEverything() {
        assertThat(TicketAccess.canView(folio, detalle, user(1L, Role.ADMINISTRADOR))).isTrue();
    }

    @Test
    @DisplayName("un folio sin revisor ni agente no se abre a un Liberador o agente cualquiera")
    void unassignedTicketIsNotOpenToStaff() {
        FolioDetalle sinAsignar = detalleWith(null, null);
        assertThat(TicketAccess.canView(folio, sinAsignar, user(REVIEWER, Role.LIBERADOR))).isFalse();
        assertThat(TicketAccess.canView(folio, sinAsignar, user(AGENT, Role.AGENTE))).isFalse();
    }
}
