package com.tickethub.enums;

/** Qué lista de folios se pide: los míos, mi bandeja de revisión, mis pendientes de agente, o todos. */
public enum TicketScope {
    MINE,       // los que yo creé (cualquier rol)
    INBOX,      // en 103 en mi bandeja (LIBERADOR; el ADMINISTRADOR ve todas)
    ASSIGNED,   // en 104 asignados a mí (AGENTE; el ADMINISTRADOR ve todos)
    ALL         // todos los folios (solo ADMINISTRADOR)
}
