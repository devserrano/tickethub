package com.tickethub.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Lo que manda el solicitante al crear un folio (TIC-01). La prioridad NO la elige él (TIC-05). */
public record CreateTicketRequest(
        @NotBlank(message = "El título es obligatorio")
        @Size(max = 120, message = "El título admite máximo 120 caracteres")
        String titulo,

        @NotBlank(message = "La descripción es obligatoria")
        @Size(max = 5000, message = "La descripción admite máximo 5000 caracteres")
        String descripcion,

        @NotNull(message = "La categoría es obligatoria")
        Short idCategoria) {

    /** Los espacios sobrantes no cuentan: un título de solo espacios es un título vacío. */
    public CreateTicketRequest {
        titulo = titulo == null ? null : titulo.trim();
        descripcion = descripcion == null ? null : descripcion.trim();
    }
}
