package com.tickethub.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades generales bajo `app:` en application.yml.
 *
 * @param frontendUrl       orígenes del front que pueden llamar a la API (CORS); pueden ser varios, separados por coma
 * @param frontendPublicUrl la dirección ÚNICA del front que se pone en los enlaces de los correos (COR-08)
 * @param mailFrom          el remitente de todos los correos
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(String frontendUrl, String frontendPublicUrl, String mailFrom) {
}
