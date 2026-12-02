package com.tickethub.dto.response;

/** Un agente al que se puede asignar un folio, con cuántos pendientes tiene (para elegir al menos cargado). */
public record AgentOption(Long id, String numeroUsuario, String nombre, int pendientes) {
}
