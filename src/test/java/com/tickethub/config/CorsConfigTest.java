package com.tickethub.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

class CorsConfigTest {

    private CorsConfiguration configFor(String frontendUrl) {
        var source = (UrlBasedCorsConfigurationSource) new CorsConfig(new AppProperties(frontendUrl, "http://localhost:5173", "no-reply@tickethub.local"))
                .corsConfigurationSource();
        return source.getCorsConfigurations().get("/**");
    }

    @Test
    @DisplayName("un solo origen")
    void singleOrigin() {
        assertThat(configFor("http://localhost:5173").getAllowedOrigins())
                .containsExactly("http://localhost:5173");
    }

    @Test
    @DisplayName("varios orígenes separados por coma, con espacios y '/' final")
    void multipleOrigins() {
        assertThat(configFor("http://localhost:5173, https://mi-front.up.railway.app/").getAllowedOrigins())
                .containsExactly("http://localhost:5173", "https://mi-front.up.railway.app");
    }

    @Test
    @DisplayName("las comas sobrantes no generan orígenes vacíos")
    void ignoresEmptyEntries() {
        assertThat(configFor("http://localhost:5173,, ,").getAllowedOrigins())
                .containsExactly("http://localhost:5173");
    }
}
