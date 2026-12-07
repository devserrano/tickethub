package com.tickethub.enums;

/** Los cuatro roles (ROL-01). Todo registro nace SOLICITANTE; solo un ADMINISTRADOR asigna los demás. */
public enum Role {
    SOLICITANTE,    // solo ve los folios que creó
    LIBERADOR,      // revisa la bandeja (estatus 103) y libera folios a un agente
    AGENTE,         // soporte: ve los folios que tiene asignados
    ADMINISTRADOR   // supervisa y administra todo
}
