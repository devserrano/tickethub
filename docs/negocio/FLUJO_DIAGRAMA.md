# Diagrama del flujo de folios

El dibujo detallado vive en tu herramienta de diagramas. Este archivo guarda tres cosas: **la leyenda**, **el diagrama de estados** (para comparar tu dibujo y para la presentación) y **lo que falta pulir** en el dibujo.
La especificación del flujo está en `FLUJO_V1.md` y las reglas en `REGLAS_DE_NEGOCIO.md`. Los diagramas están en Mermaid: GitHub e IntelliJ los dibujan solos, o se pegan en <https://mermaid.live>.

## Leyenda

| Forma | Significa |
| --- | --- |
| Óvalo con código | Un **estatus** (101 a 108) |
| Rectángulo | Una acción de una persona o del sistema |
| Rombo | Una decisión |
| ✉ · ⏸ · ▶ · ⏹ | Sale un correo · se pausa el SLA · se reanuda · se detiene |
| Carriles | **Solicitante · Liberador · Agente · Admin · Sistema** |

Los estatus están en `FLUJO_V1.md`, sección 1.

## Diagrama de estados

```mermaid
stateDiagram-v2
    direction TB
    state "101 Folio en revisión" as S101
    state "102 Folio rechazado" as S102
    state "103 En liberación (bandeja del Liberador)" as S103
    state "104 En proceso" as S104
    state "105 En espera de información" as S105
    state "106 Resuelto" as S106
    state "107 Cerrado" as S107
    state "108 Cancelado" as S108

    [*] --> S101: Solicitante crea (folio, Gemini, SLA) ✉
    S101 --> S103: Sistema lo asigna a un Liberador (reparto parejo) ✉
    S103 --> S102: Liberador rechaza con motivo ✉ ⏸
    S103 --> S104: Liberador libera y asigna agente ✉
    S103 --> S108: Liberador cancela con motivo ✉
    S102 --> S101: Solicitante corrige y se valida otra vez ▶
    S102 --> S108: Pasan 7 días sin corregir (Sistema) ✉
    S104 --> S104: Reasignar agente (Liberador o Admin)
    S104 --> S105: Agente pide información ✉ ⏸
    S105 --> S104: Solicitante responde ✉ ▶
    S104 --> S106: Agente da la solución ✉ ⏹
    S106 --> S104: Solicitante reabre (máx. 3 días y 3 veces) ✉
    S106 --> S107: Solicitante confirma o pasan 3 días (Sistema)
    S107 --> [*]
    S108 --> [*]
    note right of S108
        El Admin puede cancelar desde 101 a 106.
        El solicitante no puede retirar un folio enviado.
    end note
```

## Lo que falta pulir en el dibujo

| # | Qué |
| --- | --- |
| 1 | **Separar los correos del 104:** ✉ al asignar (agente y solicitante); ✉ al agente cuando el usuario **responde**; ✉ al agente cuando **reabre**. Hoy el correo va después de "Folio en proceso" y parece que se reenvía en cada regreso |
| 2 | La flecha "Sí" de "¿datos válidos?" (tras la corrección) debe entrar a **"Asignación del folio a bandeja Liberador"**, con la nota *al mismo Liberador* |
| 3 | En "Asignar agente": que sea AGENT, activo, **no de vacaciones** y que no sea el creador |
| 4 | Una nota: *el Admin puede cancelar desde el 101 hasta el 106 y reasignar* |
| 5 | La flecha de los **7 días** hacia el 108 (la hace el Sistema) |
| 6 | ⏸ en el 102 y el 105, ▶ al regresar y ⏹ en el 106 |
| 7 | Rol en cada caja |
| 8 | Texto: *HIGHT → HIGH · rec SLA → recalcula SLA · Urgente → ¿Urgente? · ¿CANCELADO? → ¿Cancelar folio? · "Folio RESOLVED", "Estado Closed", "ESTADO ON HOLD" → en español · acentos* |
