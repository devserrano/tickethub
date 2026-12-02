package com.tickethub.email;

import com.tickethub.config.AppProperties;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

/**
 * Manda los correos de TicketHub con dos garantías (COR-01):
 * 1. Salen DESPUÉS de que la transacción se guardó (si se deshace, el correo no sale).
 * 2. Salen EN SEGUNDO PLANO, y si fallan solo se anota en el log: la acción del folio no se deshace.
 *
 * Para mandar uno, los demás servicios llaman a {@link #queue(EmailMessage)}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final ApplicationEventPublisher publisher;
    private final AppProperties properties;

    /** Pide mandar un correo. Si hay una transacción en curso, espera a que se guarde; si no, sale de inmediato. */
    public void queue(EmailMessage message) {
        publisher.publishEvent(message);
    }

    @Async("mailExecutor")
    @TransactionalEventListener(fallbackExecution = true)
    public void onMessage(EmailMessage message) {
        if (!StringUtils.hasText(message.to())) {
            return;
        }
        try {
            Context context = new Context();
            context.setVariables(message.variables());
            context.setVariable("frontendUrl", properties.frontendPublicUrl());
            String html = templateEngine.process("email/" + message.template(), context);

            MimeMessage mime = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, "UTF-8");
            helper.setFrom(properties.mailFrom());
            helper.setTo(message.to());
            helper.setSubject(message.subject());
            helper.setText(html, true);
            mailSender.send(mime);
            log.info("Correo '{}' enviado", message.template());
        } catch (Exception e) {
            // Nunca se propaga: un correo caído no debe romper el folio (COR-01)
            log.warn("No se pudo enviar el correo '{}': {}", message.template(), e.getMessage());
        }
    }
}
