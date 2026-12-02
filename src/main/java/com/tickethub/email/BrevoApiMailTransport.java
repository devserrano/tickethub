package com.tickethub.email;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Manda por la API HTTPS de Brevo (puerto 443). Railway bloquea el SMTP saliente (puertos 25, 465 y 587) en sus
 * planes gratis, así que allá el SMTP se queda esperando hasta agotarse; HTTPS sí pasa. Es el mismo servicio y la
 * misma cuenta de Brevo, solo otra puerta. Se activa con MAIL_PROVIDER=brevo-api y BREVO_API_KEY.
 * El remitente (MAIL_FROM) debe ser uno verificado en Brevo.
 */
@Component
@ConditionalOnProperty(name = "app.mail.provider", havingValue = "brevo-api")
public class BrevoApiMailTransport implements MailTransport {

    private static final String SENDER_NAME = "TicketHub";

    private final RestClient client;
    private final String apiKey;

    @Autowired
    public BrevoApiMailTransport(@Value("${app.mail.brevo-api-url:https://api.brevo.com}") String baseUrl,
                                 @Value("${app.mail.brevo-api-key:}") String apiKey) {
        // Con tiempo límite: un correo que no responde no debe quedarse esperando para siempre
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(10).toMillis());
        factory.setReadTimeout((int) Duration.ofSeconds(15).toMillis());
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.apiKey = apiKey;
    }

    /** Para las pruebas: recibe un cliente ya armado (con un servidor falso). */
    BrevoApiMailTransport(RestClient client, String apiKey) {
        this.client = client;
        this.apiKey = apiKey;
    }

    @Override
    public void send(String from, String to, String subject, String html) {
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("Falta BREVO_API_KEY");
        }
        Map<String, Object> body = Map.of(
                "sender", Map.of("name", SENDER_NAME, "email", from),
                "to", List.of(Map.of("email", to)),
                "subject", subject,
                "htmlContent", html);
        try {
            client.post().uri("/v3/smtp/email")
                    .header("api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            // Brevo explica el rechazo en el cuerpo (p. ej. remitente no verificado); la clave nunca viaja ahí
            throw new IllegalStateException("Brevo respondió " + e.getStatusCode().value() + ": "
                    + e.getResponseBodyAsString(), e);
        }
    }
}
