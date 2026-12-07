package com.tickethub.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.tickethub.entity.Folio;
import com.tickethub.entity.FolioDetalle;
import com.tickethub.enums.Role;
import com.tickethub.enums.TicketAction;
import com.tickethub.enums.TicketStatus;
import com.tickethub.security.AuthenticatedUser;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TicketPolicyTest {

    private static final long OWNER = 10L;
    private static final long REVIEWER = 20L;
    private static final long AGENT = 30L;
    private static final long ADMIN = 1L;

    private static Folio folioIn(TicketStatus status) {
        Folio folio = new Folio();
        folio.setIdCreador(OWNER);
        folio.setIdEstatus((short) status.getId());
        return folio;
    }

    private static FolioDetalle detalle() {
        FolioDetalle d = new FolioDetalle();
        d.setIdRevisor(REVIEWER);
        d.setIdAgente(AGENT);
        return d;
    }

    private static AuthenticatedUser user(long id, Role rol) {
        return new AuthenticatedUser(id, "40" + id, "N", "A", null, id + "@x.com", "h", rol, false);
    }

    private List<TicketAction> available(TicketStatus status, long userId, Role rol) {
        return TicketPolicy.available(folioIn(status), detalle(), user(userId, rol));
    }

    @Test
    @DisplayName("en 103 el Liberador de la bandeja puede liberar, rechazar y cancelar")
    void reviewerActionsIn103() {
        assertThat(available(TicketStatus.EN_LIBERACION, REVIEWER, Role.LIBERADOR))
                .containsExactlyInAnyOrder(TicketAction.RELEASE, TicketAction.REJECT, TicketAction.CANCEL_REVIEW);
    }

    @Test
    @DisplayName("otro Liberador NO puede actuar sobre un folio que no es de su bandeja (REV-04)")
    void otherReviewerCannotAct() {
        assertThat(available(TicketStatus.EN_LIBERACION, 21L, Role.LIBERADOR)).isEmpty();
    }

    @Test
    @DisplayName("el Administrador puede hacer lo del Liberador en 103")
    void adminCanReview() {
        assertThat(available(TicketStatus.EN_LIBERACION, ADMIN, Role.ADMINISTRADOR))
                .contains(TicketAction.RELEASE, TicketAction.REJECT, TicketAction.CANCEL_REVIEW);
    }

    @Test
    @DisplayName("el solicitante no puede liberar su propio folio")
    void requesterCannotRelease() {
        assertThat(available(TicketStatus.EN_LIBERACION, OWNER, Role.SOLICITANTE)).isEmpty();
    }

    @Test
    @DisplayName("en 102 solo el dueño puede corregir y reenviar")
    void onlyOwnerResubmits() {
        assertThat(available(TicketStatus.RECHAZADO, OWNER, Role.SOLICITANTE)).containsExactly(TicketAction.RESUBMIT);
        assertThat(available(TicketStatus.RECHAZADO, REVIEWER, Role.LIBERADOR)).isEmpty();
        assertThat(available(TicketStatus.RECHAZADO, ADMIN, Role.ADMINISTRADOR)).isEmpty();
    }

    @Test
    @DisplayName("en 104 solo el agente asignado puede resolver")
    void onlyAssignedAgentResolves() {
        assertThat(available(TicketStatus.EN_PROCESO, AGENT, Role.AGENTE)).containsExactly(TicketAction.RESOLVE);
        assertThat(available(TicketStatus.EN_PROCESO, 31L, Role.AGENTE)).isEmpty();
        assertThat(available(TicketStatus.EN_PROCESO, OWNER, Role.SOLICITANTE)).isEmpty();
    }

    @Test
    @DisplayName("en 106 solo el dueño puede confirmar")
    void onlyOwnerConfirms() {
        assertThat(available(TicketStatus.RESUELTO, OWNER, Role.SOLICITANTE)).containsExactly(TicketAction.CONFIRM);
        assertThat(available(TicketStatus.RESUELTO, AGENT, Role.AGENTE)).isEmpty();
    }

    @Test
    @DisplayName("un folio cerrado o cancelado no admite ninguna acción, ni del Administrador")
    void finalStatusesAdmitNothing() {
        for (TicketStatus status : new TicketStatus[]{TicketStatus.CERRADO, TicketStatus.CANCELADO}) {
            assertThat(available(status, ADMIN, Role.ADMINISTRADOR)).isEmpty();
            assertThat(available(status, OWNER, Role.SOLICITANTE)).isEmpty();
            assertThat(available(status, REVIEWER, Role.LIBERADOR)).isEmpty();
            assertThat(available(status, AGENT, Role.AGENTE)).isEmpty();
        }
    }

    @Test
    @DisplayName("cada acción solo se acepta en su estatus de origen")
    void statusMustMatch() {
        Folio in104 = folioIn(TicketStatus.EN_PROCESO);
        assertThat(TicketPolicy.statusAllows(TicketAction.RESOLVE, in104)).isTrue();
        assertThat(TicketPolicy.statusAllows(TicketAction.RELEASE, in104)).isFalse();
        assertThat(TicketPolicy.statusAllows(TicketAction.CONFIRM, in104)).isFalse();
    }
}
