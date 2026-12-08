# Flujo de folios

## 1. Estatus

| Código | Nombre | Lo que ve el solicitante | Reloj SLA | Final |
| --- | --- | --- | --- | --- |
| 101 | Folio en revisión | Enviado | corre | no |
| 102 | Folio rechazado | Necesita tu corrección | en pausa | no |
| 103 | En liberación | En revisión | corre | no |
| 104 | En proceso | En atención | corre | no |
| 105 | En espera de información | Esperando tu respuesta | en pausa | no |
| 106 | Resuelto | Resuelto, confírmalo | detenido | no |
| 107 | Cerrado | Cerrado | detenido | sí |
| 108 | Cancelado | Cancelado | detenido | sí |

El folio nace en 101 y en la misma operación pasa a 103, asignado a un Liberador. Se queda en 101 solo si no hay un Liberador disponible. El estatus 105 pertenece a la siguiente versión.

## 2. Diagrama de estados

```mermaid
stateDiagram-v2
    direction TB
    [*] --> S101: Se crea el folio
    S101 --> S103: Se asigna a un Liberador
    S103 --> S102: Rechazar
    S103 --> S104: Liberar y asignar agente
    S103 --> S108: Cancelar
    S102 --> S101: Corregir y reenviar
    S104 --> S106: Resolver
    S106 --> S107: Confirmar
    S107 --> [*]
    S108 --> [*]
    state "101 En revisión" as S101
    state "102 Rechazado" as S102
    state "103 En liberación" as S103
    state "104 En proceso" as S104
    state "106 Resuelto" as S106
    state "107 Cerrado" as S107
    state "108 Cancelado" as S108
```

## 3. Acciones

| Acción | De → A | Quién | Datos | Correo |
| --- | --- | --- | --- | --- |
| Crear | 101 → 103 | cualquier rol | título, descripción, categoría | solicitante y Liberador |
| `RELEASE` | 103 → 104 | Liberador de la bandeja, Administrador | agente | agente y solicitante |
| `REJECT` | 103 → 102 | Liberador de la bandeja, Administrador | motivo (1 a 500) | solicitante |
| `CANCEL_REVIEW` | 103 → 108 | Liberador de la bandeja, Administrador | motivo (1 a 500) | solicitante |
| `RESUBMIT` | 102 → 103 | quien creó el folio | título, descripción y categoría (opcionales) | Liberador |
| `RESOLVE` | 104 → 106 | agente asignado, Administrador | solución (1 a 2000) | solicitante |
| `CONFIRM` | 106 → 107 | quien creó el folio | — | — |

Antes de ejecutar una acción se revisa, en este orden: si la persona puede ver el folio (`404`), si le toca la acción (`403`), si el estatus la permite (`409`) y si los datos son válidos (`400`).

## 4. Quién ve cada folio

| Rol | Ve |
| --- | --- |
| Solicitante | Los folios que creó |
| Liberador | Los que creó y los que le tocó revisar |
| Agente | Los que creó y los que tiene asignados |
| Administrador | Todos |

## 5. Asignación

- El folio va al Liberador disponible con menos folios en su bandeja; en empate, al que lleva más tiempo sin recibir uno. Nunca a quien creó el folio.
- Al corregir un folio rechazado, regresa al mismo Liberador si sigue disponible.
- El Liberador elige al agente entre los disponibles, ordenados de menor a mayor carga. Nadie atiende su propio folio.

## 6. SLA

| Prioridad | Respuesta | Resolución |
| --- | --- | --- |
| Crítica | 1 h | 4 h |
| Alta | 4 h | 24 h |
| Media | 8 h | 72 h |
| Baja | 24 h | 120 h |

- Los folios se crean con prioridad **Media**. Las horas son naturales (24/7) y están en la tabla `prioridades`.
- La respuesta se cumple al liberar el folio; la resolución, al resolverlo.
- El tiempo que un folio pasa rechazado no cuenta: al reenviarlo, las fechas límite se recorren.
- Los folios vencidos se calculan al consultar y se muestran en el dashboard y en el reporte.

## 7. Siguientes versiones

Prioridad sugerida por Gemini, solicitud de información al solicitante (105), reapertura, cierre y cancelación automáticos, vacaciones con redistribución, comentarios, administración de usuarios y métricas. La base de datos ya contempla estas funciones.
