# Flujo v1 del sistema de folios (especificación para programar)

**Estado:** borrador para congelar el **1 de diciembre de 2026**. A partir de ahí, un cambio al flujo se hace **primero aquí** y después en el código.
Las reglas numeradas están en `REGLAS_DE_NEGOCIO.md`, el dibujo en `FLUJO_DIAGRAMA.md` y la base de datos en `../datos/BASE_DE_DATOS.md`.
**Los nombres de campos que aparecen aquí (`reviewer_id`, `closed_at`...) son provisionales:** los definitivos se deciden en `BASE_DE_DATOS.md`. Los roles se escriben con sus nombres nuevos: `SOLICITANTE`, `LIBERADOR`, `AGENTE`, `ADMINISTRADOR`.

Marcas: ⏳ = decisión pendiente (con mi propuesta como valor por omisión) · ⏸ pausa el SLA · ▶ lo reanuda · ⏹ lo detiene · ✉ sale un correo.

## 1. Estatus

| Código | Nombre | Código en la base | Final | Reloj SLA | Lo que ve el solicitante |
| --- | --- | --- | --- | --- | --- |
| 101 | Folio en revisión | `PENDING_REVIEW` | no | corre | En revisión |
| 102 | Folio rechazado | `REJECTED` | no | ⏸ pausado | **Rechazado: corrige tu folio** |
| 103 | En liberación (bandeja de un Liberador) | `UNDER_REVIEW` | no | corre | En revisión |
| 104 | En proceso | `IN_PROGRESS` | no | corre | En seguimiento |
| 105 | En espera de información | `ON_HOLD` | no | ⏸ pausado | **Esperando tu respuesta** |
| 106 | Resuelto | `RESOLVED` | no | ⏹ detenido | **Resuelto: confirma** |
| 107 | Cerrado | `CLOSED` | **sí** | ⏹ detenido | Cerrado |
| 108 | Cancelado | `CANCELLED` | **sí** | ⏹ detenido | Cancelado |

El estatus **101** es breve: el folio nace ahí y, en la misma transacción, el sistema lo pasa al **103** asignándolo a un Liberador. Solo se queda en 101 si no hay Liberador disponible.

## 2. Roles y qué ve cada uno

| Rol | Ve |
| --- | --- |
| **SOLICITANTE** | Solo los folios que creó |
| **LIBERADOR** | Los folios de **su bandeja** (estatus 103), los que ya revisó (rechazó o liberó) y los que creó |
| **AGENTE** | Los que tiene asignados y los que creó |
| **ADMINISTRADOR** | **Todos**, con su estatus, y las gráficas de rendimiento |

Todos los roles pueden **crear** folios. Un folio que el usuario no puede ver responde `404` (no se revela que existe). El Admin asigna **roles**; los permisos son por rol. El Admin es quien **supervisa**: tiene acceso a **todas** las funciones y ve todo, pero el trabajo del día a día (revisar, asignar, resolver) lo hacen los otros roles. Cada acción suya queda en el historial con su nombre.

## 3. Transiciones

Convenciones: **dueño** = quien creó el folio · **Liberador de la bandeja** = `reviewer_id` · **agente asignado** = `assigned_to`.
Cada acción es `POST /tickets/{id}/actions` con `{ "action": "...", ... }`.

| # | Acción | De → A | Quién | Datos | Validaciones | Efectos | ✉ |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | *crear* (`POST /tickets`) | → 101 → **103** | cualquier rol activo | título, descripción, `categoryId` | título 1 a 120, descripción 1 a 5000, categoría activa | Gemini sugiere prioridad (4 s, si falla `MEDIA`); folio `TH-0012`; calcula SLA; se asigna Liberador | creado → dueño |
| 2 | `ASSIGN_REVIEWER` (automático) | 101 → 103 | Sistema | — | Liberador **no bloqueado**, **no de vacaciones**, **no el creador**, con **menos folios en su bandeja** (empate: el que lleva más tiempo sin recibir uno) | `reviewer_id` | folio en tu bandeja → Liberador |
| 3 | `CANCEL_REVIEW` | 103 → 108 | Liberador de la bandeja, Admin | `reason` | motivo 1 a 500 | `released_by`; `closed_at`; ⏹ | cancelado → dueño |
| 4 | `REJECT` | 103 → 102 | Liberador de la bandeja, Admin | `reason` | motivo 1 a 500 | `released_by`; `rejection_reason`; ⏸ | rechazado → dueño (con el motivo y los 7 días) |
| 5 | `RESUBMIT` | 102 → 101 → **103** | dueño | `title?`, `description?`, `categoryId?` | los mismos de crear | actualiza solo lo enviado; ▶; limpia `rejection_reason`; **vuelve al mismo Liberador** (si está de vacaciones o bloqueado, reparto parejo) | — |
| 6 | `RELEASE` | 103 → 104 | Liberador de la bandeja, Admin | `agentId` **obligatorio**, `priority?`, `categoryId?` | agente AGENTE, **no bloqueado**, **no de vacaciones**, **no el creador** | `assigned_to`; si cambió la prioridad, recalcula SLA **desde ese momento**; `responded_at` = ahora | asignado → **agente y dueño** |
| 7 | `REQUEST_INFO` | 104 → 105 | agente asignado, Admin | `message` | 1 a 2000 | comentario público; ⏸ | información → dueño |
| 8 | `RESPOND` | 105 → 104 | dueño | `message` | 1 a 2000 | comentario; ▶ (las fechas límite se recorren lo que duró la pausa) | respondió → agente |
| 9 | `RESOLVE` | 104 → 106 | agente asignado, Admin | `solution` | 1 a 5000, no solo espacios | `solution`; `resolved_at`; ⏹; marca si se venció | resuelto → dueño (con la solución) |
| 10 | `CONFIRM` | 106 → 107 | dueño | — | — | `closed_at` | — |
| 11 | `AUTO_CLOSE` | 106 → 107 | **Sistema** | — | `resolved_at` de hace **3 días o más** | `closed_at`; actor = usuario `sistema` | — |
| 12 | `REOPEN` | 106 → 104 | dueño, Admin | `reason` | hoy < `resolved_at` + 3 días; `reopen_count` < 3 | SLA de resolución **reinicia**; `reopen_count` + 1; limpia `solution`. Si el agente ya no está disponible, el sistema elige al agente disponible con menos folios ⏳ | reabierto → agente |
| 13 | `AUTO_CANCEL_REJECTED` | 102 → 108 | **Sistema** | — | **7 días** en 102 | `closed_at`; actor = `sistema` | cancelado → dueño |
| 14 | `ADMIN_CANCEL` | 101 a 106 → 108 | Admin | `reason` | motivo 1 a 500 | `closed_at`; ⏹ | cancelado → dueño (y agente si hay) |
| 15 | `REASSIGN_REVIEWER` | 103 → 103 | Admin | `reviewerId` | Liberador no bloqueado, no de vacaciones, no el creador | `reviewer_id` | folio en tu bandeja → Liberador nuevo |
| 16 | `REASSIGN_AGENT` | 104 o 105 → mismo | **Liberador** (de los folios que él liberó), Admin | `agentId` | igual que en `RELEASE` | `assigned_to`; historial | asignado → agente nuevo |

**El solicitante no puede retirar un folio ya enviado.** Mientras lo está escribiendo puede **descartarlo** y entonces no existe en el sistema. Una vez guardado, solo se corrige en el 102 (`RESUBMIT`); si no lo corrige en 7 días, se cancela solo, o lo cancela el Admin.

**Comentarios:** se permiten en los estatus **101 a 106**, no en 107 ni 108. Los comentarios **internos** (`internal: true`) solo los escribe y ve el personal. Quien cree un comentario debe poder ver el folio.

## 4. Qué botones ve cada rol en cada estatus

Es lo que devuelve `availableActions`. El front pinta **solo esos botones**.

| Estatus | Solicitante (dueño) | Liberador de la bandeja | Agente asignado | Admin |
| --- | --- | --- | --- | --- |
| 101 | — | — | — | `ASSIGN_REVIEWER`, `ADMIN_CANCEL` |
| 102 | `RESUBMIT` | solo ver | — | `ADMIN_CANCEL` |
| 103 | — | `CANCEL_REVIEW`, `REJECT`, `RELEASE` | — | las del Liberador, `REASSIGN_REVIEWER`, `ADMIN_CANCEL` |
| 104 | comentar | `REASSIGN_AGENT` (los que liberó) | `REQUEST_INFO`, `RESOLVE` | las del agente, `REASSIGN_AGENT`, `ADMIN_CANCEL` |
| 105 | `RESPOND` | `REASSIGN_AGENT` (los que liberó) | comentar | `REASSIGN_AGENT`, `ADMIN_CANCEL` |
| 106 | `CONFIRM`, `REOPEN` | — | solo ver | `REOPEN`, `ADMIN_CANCEL` |
| 107 | solo ver | solo ver | solo ver | solo ver |
| 108 | solo ver | solo ver | solo ver | solo ver |

Un usuario puede ocupar **más de un papel** en el mismo folio (por ejemplo, un agente que además lo creó). Se evalúan los papeles por separado, y con las restricciones de conflicto de interés: **nadie revisa ni se asigna su propio folio** (el Admin sí puede revisar).

## 5. Reglas de la asignación y las vacaciones

- **Reparto:** al crear, y al volver de una corrección, el sistema elige al Liberador con **menos folios en su bandeja** (los que están en 103). El reparto se hace dentro de una **transacción que bloquea el conteo**, para que dos folios simultáneos no caigan al mismo Liberador.
- **Vacaciones:** la tabla **`vacaciones`** (con la bandera `activa`), que **solo maneja el Admin**. Quien está de vacaciones **no recibe folios nuevos** y **no aparece** como opción de agente.
- **Folios que ya tenía:** al activar la bandera, el **sistema los redistribuye de manera equitativa** entre los demás Liberadores (si era Liberador) o agentes (si era agente) disponibles, y se registra en el historial. El Admin solo **marca la bandera y supervisa**. ⏳ (por omisión: automático). Si hiciera falta, el Admin también puede reasignar a mano. El dashboard muestra "folios con responsable de vacaciones" para que no se pasen.
- **Red de seguridad:** si no hubiera Liberador disponible, el folio queda en 101 y el Admin lo ve en una lista "sin revisor".
- **Bloquear o cambiar el rol** de un Liberador o agente con folios pendientes **se impide** hasta reasignarlos.
- **Siempre debe haber un Administrador sin bloquear:** no se puede bloquear ni quitar el rol al último.

## 6. Datos y límites

| Campo | Regla |
| --- | --- |
| Título | obligatorio, 1 a 120 |
| Descripción | obligatoria, 1 a 5000 |
| Motivo (`reason`) | 1 a 500 |
| Mensaje (`message`) | 1 a 2000 |
| Solución (`solution`) | 1 a 5000, no solo espacios |
| Comentario | 1 a 2000 |
| Número de folio | `TH-` + el `idFolio` con ceros (`TH-0012`); único y **no cambia nunca** |
| Prioridad | solo `BAJA`, `MEDIA`, `ALTA`, `CRITICA` |
| Listas | página máxima de 50; el orden solo acepta una lista fija de campos |

## 7. SLA y tareas automáticas

| Prioridad | Respuesta | Resolución |
| --- | --- | --- |
| `CRITICA` | 1 h | 4 h |
| `ALTA` | 4 h | 24 h |
| `MEDIA` | 8 h | 72 h |
| `BAJA` | 24 h | 120 h |

- **Horas naturales** (24/7). Se calcula al crear, con la prioridad que sugiere Gemini.
- **Respuesta:** se cumple cuando el folio pasa a 104 (`RELEASE`). **Resolución:** cuando pasa a 106.
- **⏸ en 102 y 105**; al salir, las fechas límite se recorren lo que duró la pausa.
- **Cambio de prioridad** (en `RELEASE`): se recalcula desde ese momento.
- **Reabrir:** el SLA de resolución reinicia con las horas de su prioridad.
- **"Vencido" no se guarda: se calcula** al listar, comparando la fecha límite con la hora actual (solo para estatus abiertos y sin pausa).
- **Tareas programadas** (una vez al día, por la mañana, zona **America/Mexico_City**; Railway corre en UTC): `AUTO_CLOSE` (106 con 3 días) y `AUTO_CANCEL_REJECTED` (102 con 7 días). Cierran con hasta un día de retraso, y es aceptable.
- Las dos tareas usan `UPDATE ... WHERE estatus = X`, así que son seguras de repetir.

## 8. Correos

| Plantilla | A quién | Cuándo | Alcance |
| --- | --- | --- | --- |
| `ticket-created` | dueño | al crear (folio y tiempo estimado de atención) | MVP |
| `ticket-rejected` | dueño | `REJECT` (con motivo y los 7 días) | MVP |
| `ticket-assigned` | agente **y** dueño | `RELEASE`, `REASSIGN_AGENT` | MVP |
| `info-requested` | dueño | `REQUEST_INFO` | MVP |
| `ticket-resolved` | dueño | `RESOLVE` (con la solución y los 3 días) | MVP |
| `ticket-cancelled` | dueño (y agente si hay) | `CANCEL_REVIEW`, `ADMIN_CANCEL`, `AUTO_CANCEL_REJECTED` | MVP |
| `password-reset` | quien lo pide | recuperar contraseña | MVP |
| `ticket-reopened` | agente | `REOPEN` | MVP |
| `user-responded` | agente | `RESPOND` | MVP |
| `new-folio` | Liberador | `ASSIGN_REVIEWER` y `REASSIGN_REVIEWER` (te llegó un folio a tu bandeja) | MVP |
| `sla-warning` | agente y Liberador | el SLA está por vencer | ⏳ después del MVP |

**Hay correos para el solicitante y para el personal**, siempre de trabajo (nada de publicidad ni avisos que no sean del flujo). Los correos salen **después del commit** y en segundo plano: si fallan, la acción ya quedó hecha. Si el destinatario está bloqueado, se omite. Nunca llevan comentarios internos. Al solicitante se le muestra un **"tiempo estimado de atención"**, no una fecha límite.

## 9. Lo que el flujo exige de la base de datos

Sin nombres definitivos (esos se deciden en `../datos/BASE_DE_DATOS.md`):

- Un **catálogo de estatus** con los códigos 101 a 108, su nombre, lo que ve el solicitante, si es final y qué hace el reloj de SLA. Incluye el **103 En liberación**.
- En cada folio: **creador**, **revisor** (quién tiene el folio en su bandeja; se conserva tras un rechazo) y **agente asignado**.
- Cuándo **cambió de estatus** por última vez (para las tareas de 3 y 7 días y los folios estancados) y cuándo **terminó**.
- Una **versión** para el bloqueo optimista (`409` si dos personas cambian el mismo folio).
- El **motivo del rechazo** y el **contador de reaperturas**.
- **De dónde salió la prioridad** (Gemini, valor por omisión o el Liberador) y si **cumplió el SLA** (respuesta y resolución).
- Las **horas de SLA** por prioridad como datos, no como código.
- Las **vacaciones** en una tabla aparte.
- Un **trackeo por folio** (`bpmManager` + `bpmInstanceTracker`): una fila por paso, una sola activa; y los cambios de campos largos (una descripción completa) por decidir.
- El usuario **`sistema`** (bloqueado, no inicia sesión).
- **Índices** para las bandejas, el reparto y las tareas diarias.

## 10. Reglas generales

1. Las transiciones viven en **una sola tabla** en el código (la usan la validación, `availableActions` y las pruebas).
2. Orden de validación: `404` (no lo puede ver) → `403` (su rol no puede) → **`409`** (el estatus no lo permite, o alguien lo modificó antes) → `400` (datos inválidos).
3. Estado y historial se guardan en **una transacción**. El historial **solo se agrega**; nunca se edita.
4. Estados finales (107 y 108) **no admiten acciones**.
5. Todo en **UTC**; el front muestra la hora local.
6. Los folios **no se borran**: se cancelan.
7. En el front, todo texto escrito por usuarios se pinta con `textContent`, nunca con `innerHTML`.

## 11. Gráficas y métricas del Admin (propuesta mínima)

| Qué | Cómo se calcula |
| --- | --- |
| Folios por estatus | Conteo agrupado por estatus |
| Folios creados por día | Últimos 30 días |
| **Cumplimiento de SLA** | % de folios resueltos que cumplieron su fecha límite |
| **Tiempo promedio de resolución** | Promedio de (resolución − creación), en horas |
| Carga por persona | Folios abiertos por Liberador y por agente |
| Vencidos | Folios abiertos que ya pasaron su fecha límite |
| Estancados | Folios con más de 4 h en la bandeja (103) |
| Con responsable de vacaciones | Folios cuyo Liberador o agente está de vacaciones |

## 12. Criterios de aceptación (las pruebas del flujo)

| # | Escenario | Resultado esperado |
| --- | --- | --- |
| 1 | Un SOLICITANTE crea un folio válido | Queda en **103** en la bandeja de un Liberador; tiene folio; sale ✉ `ticket-created` |
| 2 | Dos folios creados a la vez, con dos Liberadores | Cada Liberador recibe uno |
| 3 | El único Liberador disponible es quien creó el folio | El folio queda en **101** y aparece en "sin revisor" |
| 4 | Gemini tarda más de 4 s o falla | El folio se crea con prioridad `MEDIA` |
| 5 | Un Liberador rechaza sin motivo | `400` |
| 6 | Rechazo → corrección | 102 → 101 → 103, **al mismo Liberador**, con el mismo folio |
| 7 | Un rechazado pasa 7 días sin corregir | Lo cancela el sistema |
| 8 | El Liberador libera sin elegir agente | `400` |
| 9 | Liberar con un agente de vacaciones, bloqueado, o que creó el folio | `400` |
| 10 | Camino feliz: 103 → 104 → 106 → 107 | Todo queda en el historial, con el actor de cada paso |
| 11 | 104 → 105 → 104 | El SLA se pausa y se reanuda; las fechas se recorren |
| 12 | Reabrir a los 2 días, 1.ª vez | 106 → 104, el SLA de resolución reinicia |
| 13 | Reabrir a los 3 días y 1 minuto, o por 4.ª vez | `409` |
| 14 | Un resuelto pasa 3 días sin respuesta | Lo cierra el sistema |
| 15 | Dos Liberadores actúan a la vez sobre un folio | Uno recibe `200` y el otro `409` |
| 16 | Un SOLICITANTE abre el folio de otro | `404` |
| 17 | Un SOLICITANTE manda un comentario interno | `403` |
| 18 | Acción sobre un folio 107 o 108 | `409` |
| 19 | El Admin marca vacaciones a un Liberador | Deja de recibir folios y sus folios se pueden reasignar |
| 20 | Bloquear a un agente con folios en proceso | Se impide con un mensaje |
| 21 | Quitar el rol Admin al último Admin | Se bloquea |
| 22 | Falla el envío de un correo | La acción del folio **no** se deshace |
| 23 | Un SOLICITANTE intenta una acción que no es de su rol (por ejemplo `ADMIN_CANCEL`) | `403` |
| 24 | Un SOLICITANTE intenta cancelar o retirar su folio ya enviado, incluso en el 102 | No hay botón y el back responde `403` |
| 25 | Un Liberador reasigna el agente de un folio que él liberó | `200`; sale ✉ al agente nuevo |
| 26 | Un Liberador intenta reasignar el agente de un folio que no liberó | `404` |
| 27 | Se marcan vacaciones a un agente | No aparece al asignar y sus folios se redistribuyen |
| 28 | Crear un folio, responder una solicitud de información y reabrir | Salen ✉ al Liberador, al agente y al agente, respectivamente |
| 29 | Un folio queda en 101 sin revisor (no había Liberador disponible) | La tarea diaria lo asigna cuando haya uno |

## 13. Decisiones

**Resueltas el 28 de noviembre**

| Decisión | Resultado |
| --- | --- |
| ¿El solicitante puede retirar su folio? | **No.** Solo lo descarta mientras lo escribe. En el 102 solo corrige (o se cancela a los 7 días) |
| ¿Quién reasigna agentes? | **El Liberador** (de los folios que liberó) y el Admin |
| ¿Cuál es el papel del Admin? | **Supervisa**: acceso a todo, sin trabajo diario obligatorio |
| ¿Correos al personal? | **Sí**: son de trabajo (folio en la bandeja, asignación, respuesta del usuario, reapertura) |

**Pendientes (con valor por omisión)**

| Decisión | Valor por omisión |
| --- | --- |
| Al marcar vacaciones, ¿el sistema redistribuye los folios solo? | Sí, de manera equitativa |
| Al reabrir con el agente no disponible | El sistema elige al disponible con menos folios |
| Hora de las tareas diarias | 6:00 America/Mexico_City |
| Correo `sla-warning` (SLA por vencer) | Después del MVP |


## 14. Estrategia de pruebas

1. **Unitarias, sin base de datos:** la tabla de transiciones (todas las combinaciones de estatus, acción y rol), el cálculo del SLA con un reloj controlado y el reparto de Liberadores.
2. **De integración, con MySQL real** (Testcontainers; GitHub Actions trae Docker y en tu compu necesitas Docker prendido): los criterios de aceptación de la sección 12.
3. Una colección de **Postman** con el camino feliz y una prueba de humo de **k6**.
4. `mvn verify` debe pasar **antes de cada merge** a `integracion`.

## 15. Orden de construcción

| Paso | Qué |
| --- | --- |
| 0 | Congelar el flujo y la base de datos (1 de diciembre) |
| 1 | Base de datos nueva (esquema y datos semilla) y ajustar el login y `usuarios` |
| 2 | La tabla de transiciones y sus pruebas (sin base de datos) |
| 3 | Entidades, crear folio, listas, visibilidad y `availableActions` |
| 4 | Acciones, comentarios, historial y bloqueo optimista |
| 5 | Reparto de Liberadores y vacaciones |
| 6 | SLA y tareas diarias |
| 7 | Correos (al solicitante y al personal) y recuperar contraseña |
| 8 | Gemini |
| 9 | Administración de usuarios y categorías, y gráficas |
| 10 | Front: cada pantalla justo **después** del paso de back que usa |

Congelar el código el **8 de diciembre**; el 9 y el 10, ensayo y entrega.
