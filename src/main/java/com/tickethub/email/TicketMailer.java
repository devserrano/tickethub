package com.tickethub.email;

import com.tickethub.entity.User;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

// correos de cada accion del folio
@Component
@RequiredArgsConstructor
public class TicketMailer {

    private final EmailService emailService;

    public void assignedToAgent(User agent, String folio, String titulo) {
        send(agent, "Se te asignó el folio " + folio, "Folio asignado a ti", folio, titulo,
                "El Liberador te asignó este folio. Ya puedes atenderlo desde tus pendientes.", null, null);
    }

    public void assignedToOwner(User owner, String folio, String titulo, String agentName) {
        send(owner, "Tu folio " + folio + " ya tiene quien lo atienda", "Tu folio fue asignado", folio, titulo,
                "Ya está asignado a " + agentName + ", que se encargará de resolverlo.", null, null);
    }

    public void rejected(User owner, String folio, String titulo, String reason) {
        send(owner, "Tu folio " + folio + " necesita una corrección", "Necesitamos que corrijas tu folio", folio, titulo,
                "El Liberador revisó tu folio y pide una corrección. Entra a TicketHub, corrígelo y vuelve a enviarlo "
                        + "dentro de los próximos 7 días.", "Motivo", reason);
    }

    public void cancelled(User owner, String folio, String titulo, String reason) {
        send(owner, "Tu folio " + folio + " fue cancelado", "Tu folio fue cancelado", folio, titulo,
                "El folio se canceló y ya no admite cambios.", "Motivo", reason);
    }

    public void resolved(User owner, String folio, String titulo, String solution) {
        send(owner, "Tu folio " + folio + " fue resuelto", "Tu folio fue resuelto", folio, titulo,
                "El agente dio una solución. Entra a TicketHub para confirmarla y cerrar el folio.", "Solución", solution);
    }

    public void backInInbox(User reviewer, String folio, String titulo) {
        send(reviewer, "Te llegó de nuevo el folio " + folio, "Folio corregido en tu bandeja", folio, titulo,
                "El solicitante corrigió el folio que habías rechazado. Revísalo desde tu bandeja.", null, null);
    }

    private void send(User to, String subject, String heading, String folio, String titulo, String message,
                      String highlightLabel, String highlight) {
        if (to == null || to.isBloqueado()) {
            return;
        }
        Map<String, Object> vars = new HashMap<>();
        vars.put("nombre", to.getNombres());
        vars.put("encabezado", heading);
        vars.put("folio", folio);
        vars.put("titulo", titulo);
        vars.put("mensaje", message);
        vars.put("destacadoEtiqueta", highlightLabel);
        vars.put("destacado", highlight);
        emailService.queue(new EmailMessage(to.getEmail(), subject, "ticket-update", vars));
    }
}
