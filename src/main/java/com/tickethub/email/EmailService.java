package com.tickethub.email;

import com.tickethub.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final MailTransport transport;
    private final TemplateEngine templateEngine;
    private final ApplicationEventPublisher publisher;
    private final AppProperties properties;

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

            transport.send(properties.mailFrom(), message.to(), message.subject(), html);
            log.info("Correo '{}' enviado", message.template());
        } catch (Exception e) {
            log.warn("No se pudo enviar el correo '{}': {}", message.template(), e.getMessage());
        }
    }
}
