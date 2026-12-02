package com.tickethub.email;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.test.web.client.MockRestServiceServer;

class BrevoApiMailTransportTest {

    private MockRestServiceServer server;
    private BrevoApiMailTransport transport;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.brevo.com");
        server = MockRestServiceServer.bindTo(builder).build();
        transport = new BrevoApiMailTransport(builder.build(), "clave-de-prueba");
    }

    @Test
    @DisplayName("manda a la API de Brevo con la clave en el header y el correo bien armado")
    void sendsExpectedRequest() throws Exception {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "clave-de-prueba"))
                .andExpect(jsonPath("$.sender.email").value("yo@correo.com"))
                .andExpect(jsonPath("$.sender.name").value("TicketHub"))
                .andExpect(jsonPath("$.to[0].email").value("ana@correo.com"))
                .andExpect(jsonPath("$.subject").value("Tu folio TH-0001 fue creado"))
                .andExpect(jsonPath("$.htmlContent").value("<p>Hola</p>"))
                .andRespond(withSuccess("{\"messageId\":\"<abc@brevo>\"}", MediaType.APPLICATION_JSON));

        transport.send("yo@correo.com", "ana@correo.com", "Tu folio TH-0001 fue creado", "<p>Hola</p>");

        server.verify();
    }

    @Test
    @DisplayName("si Brevo rechaza el correo (p. ej. remitente no verificado) se lanza un error con el motivo")
    void reportsBrevoRejection() {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"message\":\"Sender is not valid\"}"));

        assertThatThrownBy(() -> transport.send("yo@correo.com", "ana@correo.com", "x", "<p>x</p>"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("400")
                .hasMessageContaining("Sender is not valid");
    }

    @Test
    @DisplayName("sin BREVO_API_KEY no intenta mandar nada")
    void failsWithoutApiKey() {
        BrevoApiMailTransport withoutKey = new BrevoApiMailTransport(RestClient.create(), "");

        assertThatThrownBy(() -> withoutKey.send("yo@correo.com", "ana@correo.com", "x", "<p>x</p>"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BREVO_API_KEY");
    }
}
