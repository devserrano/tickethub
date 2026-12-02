package com.tickethub.email;

import java.util.Map;

/**
 * Un correo por mandar: a quién, el asunto, qué plantilla usar (templates/email/NOMBRE.html) y sus datos.
 * Es solo una "solicitud": el envío real ocurre después de guardar, en {@link EmailService}.
 */
public record EmailMessage(String to, String subject, String template, Map<String, Object> variables) {
}
