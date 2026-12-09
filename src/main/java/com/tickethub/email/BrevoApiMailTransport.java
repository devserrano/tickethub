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

// en railway el correo sale por la api de brevo
@Component
@ConditionalOnProperty(name = "app.mail.provider", havingValue = "brevo-api")
public class BrevoApiMailTransport implements MailTransport {

    private static final String SENDER_NAME = "TicketHub";

    private final RestClient client;
    private final String apiKey;

    @Autowired
    public BrevoApiMailTransport(@Value("${app.mail.brevo-api-url:https://api.brevo.com}") String baseUrl,
                                 @Value("${app.mail.brevo-api-key:}") String apiKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(10).toMillis());
        factory.setReadTimeout((int) Duration.ofSeconds(15).toMillis());
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.apiKey = apiKey;
    }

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
            throw new IllegalStateException("Brevo respondió " + e.getStatusCode().value() + ": "
                    + e.getResponseBodyAsString(), e);
        }
    }
}
