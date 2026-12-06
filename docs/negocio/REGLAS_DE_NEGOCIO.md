# Reglas de negocio de TicketHub

**Para qué sirve este documento:** aquí queda **escrita cada regla del sistema**, con un número fijo. Ninguna regla vive solo en la cabeza de alguien ni en un chat.
Si una regla no está aquí, **no es una regla**. Si cambia, se cambia **aquí primero** (y se anota en la bitácora del final) y después en el código.

- **Vocabulario:** en el negocio **siempre se dice "folio"** (no "folio"); los roles y los campos se escriben con los nombres **nuevos** (`SOLICITANTE`, `AGENTE`, `ADMINISTRADOR`, la vista `usuariosBloqueados`...). El código actual todavía usa los viejos hasta la migración.
- Los detalles del flujo (qué acción, qué datos, qué correo) están en `FLUJO_V1.md`. Aquí están las **reglas** en una sola lista.
- El dibujo está en `FLUJO_DIAGRAMA.md` y la base de datos en `BASE_DE_DATOS.md`.

**Estado de cada regla:** ✅ ya está programada y probada · 🔨 por programar · ⏳ pendiente de decidir.
**Referencia:** `T#` = número de transición en `FLUJO_V1.md` §3 · `P#` = criterio de aceptación en `FLUJO_V1.md` §12.

---

## 1. Cuentas y autenticación (AUT)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| AUT-01 | El registro es abierto y **todo registro nace con rol SOLICITANTE**. Solo un Admin cambia roles | ✅ | |
| AUT-02 | El correo es único y se guarda **en minúsculas y sin espacios** | ✅ | |
| AUT-03 | La contraseña tiene de **8 a 72 caracteres** y se guarda con **BCrypt**; nunca en claro | ✅ | |
| AUT-04 | El login devuelve un **token JWT que dura 60 minutos**; el servidor no guarda sesiones | ✅ | |
| AUT-05 | Un correo inexistente, una contraseña incorrecta y una cuenta bloqueada dan **el mismo mensaje** ("Correo o contraseña incorrectos"), para no revelar qué correos existen | ✅ | |
| AUT-06 | Un usuario **bloqueado pierde el acceso al instante**, aunque su token no haya vencido | ✅ | |
| AUT-07 | Un token vencido, alterado o falso responde `401` | ✅ | |
| AUT-08 | Recuperar contraseña: responde **siempre `200`** (exista o no el correo); el enlace es de **un solo uso**, vence a los **30 minutos** y el token se guarda **como hash** | 🔨 | |
| AUT-09 | Cambiar la contraseña desde el perfil exige la **contraseña actual** | 🔨 | |
| AUT-10 | Cerrar sesión es **borrar el token** en el navegador; no hay ruta en el servidor | ✅ | |
| AUT-11 | Un usuario recién registrado puede crear folios desde su primer inicio de sesión | ✅ | |
| AUT-12 | El usuario **inicia sesión con su correo** (así se queda). El `numeroUsuario` es un identificador visible y **no** se usa para entrar | 🔨 | |
| AUT-13 | El `numeroUsuario` lo **genera el sistema**, **empieza en 4001** (4000 + `idUsuario`), es único y no cambia nunca | 🔨 | |

## 2. Roles, permisos y visibilidad (ROL)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| ROL-01 | Hay **cuatro roles**: SOLICITANTE (solicitante), LIBERADOR, AGENTE y ADMINISTRADOR. Los permisos son **por rol**, no uno por uno por usuario | ✅ | |
| ROL-02 | Solo el ADMINISTRADOR cambia roles, bloquea y desbloquea usuarios y marca vacaciones | 🔨 | |
| ROL-03 | El ADMINISTRADOR **no puede quitarse su propio rol ni bloquearse** | 🔨 | |
| ROL-04 | **Siempre debe existir al menos un ADMINISTRADOR activo**: no se puede bloquear ni quitar el rol al último | 🔨 | P21 |
| ROL-05 | **Todos los roles pueden crear folios** | 🔨 | P1 |
| ROL-06 | El **SOLICITANTE** ve solo los folios que creó | 🔨 | P16 |
| ROL-07 | El **LIBERADOR** ve los folios de **su bandeja** (estatus 103), los que ya revisó y los que creó | 🔨 | |
| ROL-08 | El **AGENTE** ve los folios que tiene asignados y los que creó | 🔨 | |
| ROL-09 | El **ADMINISTRADOR** ve **todos** los folios, su estatus y las gráficas de rendimiento | 🔨 | |
| ROL-10 | Un folio que el usuario no puede ver responde **`404`** (no se revela que existe) | 🔨 | P16 |
| ROL-11 | El ADMINISTRADOR **supervisa**: tiene acceso a **todas** las funciones, pero el trabajo del día a día lo hacen los otros roles | 🔨 | |
| ROL-12 | Cada acción del ADMINISTRADOR queda en el historial **con su nombre** como actor | 🔨 | |
| ROL-13 | Un usuario puede tener **más de un papel** en el mismo folio (por ejemplo, agente y creador); se evalúan por separado | 🔨 | |
| ROL-14 | **Conflicto de interés:** nadie revisa ni se asigna su propio folio. El ADMINISTRADOR sí puede revisar | 🔨 | P3 |
| ROL-15 | Bloquear a un usuario **no borra sus folios**: se conservan | 🔨 | |
| ROL-16 | Si el **dueño** de un folio está bloqueado y el folio queda en el 105, **solo el Admin** puede cancelarlo | 🔨 | |

### Bloqueos (BLO)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| BLO-01 | **Solo el Admin** bloquea y desbloquea usuarios | 🔨 | |
| BLO-02 | Todo bloqueo lleva **motivo obligatorio** (1 a 500) y un **tipo**: `BLOQUEO` (temporal, por decisión del Admin) o `BAJA` (el usuario ya no está en la empresa) | 🔨 | |
| BLO-03 | Los datos del **bloqueo vigente** (tipo, motivo, cuándo y quién) viven **en `usuarios`**. Cada bloqueo y desbloqueo queda además en la **bitácora administrativa**, que guarda el historial | 🔨 | |
| BLO-04 | Un usuario está **bloqueado** si `bloqueado = 1` en `usuarios`. **`usuariosBloqueados` es una vista**: un atajo que muestra **los mismos datos**, y por ser vista **nunca puede contradecirse** con `usuarios` | 🔨 | |
| BLO-05 | Un usuario bloqueado **no inicia sesión**, no recibe folios nuevos, no aparece como agente y no recibe correos | 🔨 | |
| BLO-06 | La base de datos **impide datos incoherentes**: si `bloqueado = 1` deben estar el tipo, el motivo, la fecha y el administrador; si es 0, deben estar vacíos | 🔨 | |
| BLO-07 | El usuario `sistema` está **siempre bloqueado** | 🔨 | |
| BLO-08 | Si un **solicitante** se bloquea o se da de baja con folios abiertos (102, 105, 106), el **Administrador se encarga**: los cancela con `ADMIN_CANCEL` (motivo obligatorio, REV/AGE no aplican). El sistema **no impide** el bloqueo; solo muestra al Admin cuántos folios abiertos tiene el usuario antes de confirmar | ✅ decidido 2026-11-29 | R7 |

## 3. Creación del folio (TIC)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| TIC-01 | **Título** obligatorio de 1 a 120 caracteres; **descripción** obligatoria de 1 a 5000; la **categoría** debe existir y estar **activa** | 🔨 | T1 |
| TIC-02 | El **número de folio** tiene el formato `TH-0012`, es **único** y **no cambia nunca** (ni al corregir ni al reabrir) | 🔨 | |
| TIC-03 | **Una vez enviado, nadie edita el folio.** Solo se corrige en el estatus 102 y solo lo hace el dueño | 🔨 | T5 |
| TIC-04 | El solicitante **no puede retirar un folio ya enviado**. Mientras lo escribe puede **descartarlo** y entonces no existe en el sistema | 🔨 | P24 |
| TIC-05 | El solicitante **no elige la prioridad**: la sugiere Gemini y la confirma el Liberador | 🔨 | |
| TIC-06 | Los folios **nunca se borran**: se cancelan (estatus 108) | 🔨 | |
| TIC-07 | **Orden al crear:** se guarda el folio y se le genera su número (101) → Gemini sugiere prioridad → se calcula el SLA → sale el correo de "creado" → el sistema lo asigna a la bandeja de un Liberador (103) | 🔨 | P1 |
| TIC-08 | La creación se hace **en dos pasos**: primero se guarda (así Gemini no retiene la base de datos mientras responde) y después se completan prioridad, SLA y revisor. Si el segundo paso falla, el folio **queda en 101** y la tarea diaria lo retoma | 🔨 | P29 |
| TIC-09 | Un folio admite **hasta 5 archivos adjuntos** (imagen JPG o PNG, o PDF) de **hasta 5 MB** cada uno. Los sube quien puede ver el folio mientras no esté cerrado ni cancelado, y los descarga quien puede verlo. El tipo se decide por el **contenido** del archivo, no por su extensión. Un adjunto no se edita ni se borra. *(Decisión del 5 de diciembre: el profesor exige guardar un archivo)* | ✅ | |

## 4. Estatus y transiciones (EST)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| EST-01 | Hay **8 estatus**: 101 Folio en revisión · 102 Folio rechazado · 103 En liberación · 104 En proceso · 105 En espera de información · 106 Resuelto · 107 Cerrado · 108 Cancelado | 🔨 | |
| EST-02 | **Solo existen las transiciones de `FLUJO_V1.md` §3.** Cualquier otra se rechaza | 🔨 | |
| EST-03 | **Orden de validación** de cualquier acción: `404` (no lo puede ver) → `403` (su rol no puede) → `409` (el estatus no lo permite o alguien lo modificó antes) → `400` (datos inválidos) | 🔨 | |
| EST-04 | Los estatus **107 Cerrado y 108 Cancelado son finales**: no admiten ninguna acción | 🔨 | P18 |
| EST-05 | Cada cambio de estatus se guarda **en la misma transacción** que el cambio y su historial | 🔨 | |
| EST-06 | Las transiciones viven en **una sola tabla** del código; de ahí salen la validación, los botones disponibles (`availableActions`) y las pruebas | 🔨 | |
| EST-07 | El solicitante ve los estatus con **otros nombres**: 101 y 103 como "En revisión", 102 "Rechazado: corrige tu folio", 104 "En seguimiento", 105 "Esperando tu respuesta", 106 "Resuelto: confirma" | 🔨 | |
| EST-08 | El estatus **101 es breve**: el folio pasa al 103 en la misma operación. Solo se queda en 101 si no hay Liberador disponible | 🔨 | P3 |

### Flujos (FLU)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| FLU-01 | Existe un **catálogo de flujos** (`flujos`). Hoy hay uno: **`solicitudTicket`** (id 1) | 🔨 | |
| FLU-02 | **Todo folio, de cualquier flujo,** se guarda en **`docGeneral`**, con el `idFlujo` al que pertenece | 🔨 | |
| FLU-03 | El flujo **0 ("todos")** es solo una **etiqueta de catálogo** para lo que aplica a todos los flujos. **Ningún folio puede pertenecer al flujo 0** (lo impide la base de datos) | 🔨 | |
| FLU-04 | Las **banderas** de un flujo (usar Gemini, permitir reapertura, cierre automático, cancelación automática) son **columnas booleanas** de `flujos`; sus **parámetros** (días para corregir, confirmar y reabrir, máximo de reaperturas, segundos de Gemini) son columnas numéricas. **No viven en el código** | 🔨 | |
| FLU-05 | Cada estatus tiene una **descripción detallada** en la tabla `estatus`. Los folios **no la copian**: la consultan | 🔨 | |
| FLU-06 | Los comentarios y los correos cuelgan del **`idFolio`**, así que sirven a **todos los flujos** | 🔨 | |
| FLU-07 | El **folio visible** (`TH-0001`) se arma con `TH-` y el número (`idFolio`) con ceros; no se guarda aparte ni hay prefijo por flujo (se agrega si algún día hay un segundo flujo) | 🔨 | |
| FLU-08 | Los estatus de cada flujo usan un **rango de ids**: flujo 1 → **100 a 199**, flujo 2 → 200 a 299, compartidos (flujo 0) → 0 a 99. La base de datos **impide mezclarlos**: un folio no puede tener el estatus de otro flujo | 🔨 | |
| FLU-09 | `docGeneral` guarda **lo más importante del folio** (lo necesario para listar y filtrar); **toda** la información del folio de `solicitudTicket` vive en `docTicketDetalle`, **1 a 1** con `docGeneral` | 🔨 | |
| FLU-10 | `docGeneral` lleva **`idBpmManager`** (llave foránea, obligatoria y única): cada folio nace con el suyo, nuevo. Ver TRK | ⏳ | |

## 5. Revisión y bandeja del Liberador (REV)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| REV-01 | **Reparto:** el folio va al Liberador **no bloqueado, no de vacaciones, que no sea quien creó el folio y que tenga menos folios en su bandeja** (los que están en 103). Si hay empate, al que lleva más tiempo sin recibir uno | 🔨 | T2, P2 |
| REV-02 | El reparto se hace **dentro de una transacción que bloquea el conteo**, para que dos folios simultáneos no caigan al mismo Liberador | 🔨 | P2 |
| REV-03 | **Siempre habrá un Liberador disponible.** Aun así, si no hubiera ninguno, el folio queda en 101 y el Admin lo ve en una lista "sin revisor" | 🔨 | P3, P29 |
| REV-04 | Solo el **Liberador de la bandeja** (o el Admin) decide sobre el folio; los demás Liberadores no lo ven | 🔨 | P15 |
| REV-05 | Desde el 103 el Liberador tiene **tres salidas**: cancelar (motivo), rechazar (motivo) o liberar (con agente) | 🔨 | T3, T4, T6 |
| REV-06 | **Rechazar:** motivo obligatorio (1 a 500), el SLA se pausa y sale correo al solicitante con el motivo | 🔨 | T4, P5 |
| REV-07 | **Cancelar:** motivo obligatorio (1 a 500), el estatus pasa a 108 y sale correo al solicitante. El registro **no se borra** | 🔨 | T3 |
| REV-08 | **Liberar:** el **agente es obligatorio** (el folio nunca queda suelto); la prioridad y la categoría son opcionales; si la prioridad cambió, se recalcula el SLA | 🔨 | T6, P8 |
| REV-09 | **Corrección:** al corregir, el folio vuelve a 101 y de ahí a 103 **con el mismo Liberador** que lo revisó. Si en ese momento está de vacaciones o bloqueado, se reparte a otro | 🔨 | T5, P6 |
| REV-10 | Si el solicitante **no corrige en 7 días**, el sistema cancela el folio y avisa por correo | 🔨 | T13, P7 |
| REV-11 | En el estatus 102 el solicitante **solo puede corregir**; no puede cancelar | 🔨 | P24 |
| REV-12 | Cada Liberador ve el contador **"Por revisar (N)"** con los folios de su bandeja | 🔨 | |
| REV-13 | El Liberador no ve los folios de **otra** bandeja | 🔨 | P15 |
| REV-14 | Bloquear o cambiar el rol de un Liberador con folios en su bandeja **se impide** hasta reasignarlos | 🔨 | P20 |

## 6. Asignación y trabajo del agente (AGE)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| AGE-01 | El agente asignado debe tener rol **AGENTE**, **no estar bloqueado**, **no estar de vacaciones** y **no ser quien creó el folio** | 🔨 | P9 |
| AGE-02 | **Todo folio en 104 o 105 tiene un agente asignado**; nunca queda suelto | 🔨 | |
| AGE-03 | Al asignar, la lista muestra **cuántos folios abiertos tiene cada agente** y sugiere el que tenga menos. No aparecen los de vacaciones | 🔨 | |
| AGE-04 | **Reasignar un agente** lo hace el **Liberador** (en los folios que él liberó) o el Admin; el agente nuevo recibe un correo | 🔨 | T16, P25, P26 |
| AGE-05 | Solo el **agente asignado** (o el Admin) puede pedir información o resolver | 🔨 | |
| AGE-06 | **Pedir información:** mensaje obligatorio; el folio pasa a 105 y el SLA se pausa | 🔨 | T7 |
| AGE-07 | **Resolver:** la solución es obligatoria (1 a 5000, no solo espacios); el folio pasa a 106 y el SLA se detiene | 🔨 | T9 |
| AGE-08 | Bloquear o cambiar el rol de un agente con folios en 104 o 105 **se impide** hasta reasignarlos | 🔨 | P20 |
| AGE-09 | La **primera respuesta** del SLA se registra cuando el folio pasa a 104 | 🔨 | |

## 7. Vacaciones (VAC)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| VAC-01 | Las vacaciones viven en la **tabla `vacaciones`** (con la llave al usuario y la bandera `activa`); **solo el Admin** las marca y las quita. Solo aplican a LIBERADOR y AGENTE | 🔨 | P27 |
| VAC-02 | Quien está de vacaciones **no recibe folios nuevos** y **no aparece** como opción de agente | 🔨 | P27 |
| VAC-03 | Al activar la bandera, el sistema **redistribuye de manera equitativa** los folios que esa persona tenía (bandeja o en proceso). El Admin solo marca la bandera y supervisa | ⏳ | P27 |
| VAC-04 | Si un usuario responde o reabre un folio cuyo agente está de vacaciones, el folio va al **agente disponible con menos folios** | ⏳ | T12 |
| VAC-05 | El dashboard del Admin muestra los **folios con responsable de vacaciones** | 🔨 | |
| VAC-06 | Las vacaciones **no pausan** el SLA | 🔨 | |
| VAC-07 | Cada periodo de vacaciones **queda guardado**: quién, cuándo empezó y cuándo terminó | 🔨 | |

## 8. SLA y tiempos (SLA)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| SLA-01 | Tiempos por prioridad (respuesta / resolución): **CRITICA 1 h / 4 h · ALTA 4 h / 24 h · MEDIA 8 h / 72 h · BAJA 24 h / 120 h** | 🔨 | |
| SLA-02 | Las horas son **naturales** (24/7), sin horario laboral | 🔨 | |
| SLA-03 | El SLA se calcula **al crear**, con la prioridad definitiva (después de Gemini) | 🔨 | T1 |
| SLA-04 | El SLA de **respuesta** se cumple cuando el folio pasa a 104; el de **resolución**, cuando pasa a 106 | 🔨 | |
| SLA-05 | El reloj **se pausa en 102 y 105**; al salir, las fechas límite se **recorren** lo que duró la pausa | 🔨 | P11 |
| SLA-06 | Si cambia la prioridad al liberar, el SLA se **recalcula desde ese momento** | 🔨 | T6 |
| SLA-07 | Al **reabrir**, el SLA de resolución **reinicia** con las horas de su prioridad | 🔨 | P12 |
| SLA-08 | En 106, 107 y 108 el reloj **ya no importa** | 🔨 | |
| SLA-09 | **"Vencido" no se guarda: se calcula** al listar (fecha límite contra hora actual, en estatus abiertos y sin pausa). Al resolver sí se guarda si **cumplió o no** | 🔨 | |
| SLA-10 | Al solicitante se le muestra un **"tiempo estimado de atención"**, no una fecha límite | 🔨 | |

## 9. Cierre y reapertura (CIE)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| CIE-01 | Solo el **dueño** confirma una solución | 🔨 | T10 |
| CIE-02 | Si el dueño **no responde en 3 días**, el sistema cierra el folio (107) | 🔨 | T11, P14 |
| CIE-03 | **Reabrir:** dentro de **3 días** de resuelto y **máximo 3 veces**; motivo obligatorio (1 a 500) | 🔨 | T12, P12, P13 |
| CIE-04 | La reapertura y el cierre automático usan el **mismo corte** de 3 días, así que nunca se cumplen a la vez | 🔨 | P13 |
| CIE-05 | Al reabrir, la solución anterior **queda en el historial** y el campo se limpia hasta la nueva resolución | 🔨 | |
| CIE-06 | Reabrir una cuarta vez, o fuera de los 3 días, responde `409` | 🔨 | P13 |

## 10. Comentarios (COM)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| COM-01 | Se permiten comentarios en los estatus **101 a 106**; **no** en 107 ni 108 (solo lectura) | 🔨 | |
| COM-02 | Los comentarios **internos** los escribe y los ve **solo el personal**. Un SOLICITANTE que intenta mandarlo recibe `403` | 🔨 | P17 |
| COM-03 | Un comentario tiene de 1 a 2000 caracteres; vacío o solo espacios, `400` | 🔨 | |
| COM-04 | Quien comenta debe poder **ver el folio** | 🔨 | |
| COM-05 | Un comentario del dueño en 105 **no cambia el estatus**; solo `RESPOND` lo hace | 🔨 | |
| COM-06 | Los comentarios internos **nunca** salen en correos ni en respuestas al SOLICITANTE | 🔨 | |

## 11. Correos (COR)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| COR-01 | Los correos salen **después de guardar** y **en segundo plano**. Si fallan, la acción del folio **no se deshace** | 🔨 | P22 |
| COR-02 | A un destinatario bloqueado **no se le manda** correo | 🔨 | |
| COR-03 | Hay correos para el **solicitante** y para el **personal**, siempre **de trabajo** | 🔨 | P28 |
| COR-04 | Al **solicitante**: folio creado, rechazado (con motivo y los 7 días), pedir información, resuelto (con la solución), cancelado y recuperar contraseña | 🔨 | |
| COR-05 | Al **Liberador**: te llegó un folio a tu bandeja | 🔨 | P28 |
| COR-06 | Al **agente**: te asignaron un folio, el usuario respondió, el folio se reabrió | 🔨 | P28 |
| COR-07 | Al **agente y al solicitante**: cuando se libera y se asigna el agente | 🔨 | |
| COR-08 | Los enlaces de los correos usan la dirección del front configurada (`FRONTEND_URL`) | 🔨 | |
| COR-09 | El aviso de "SLA por vencer" queda **para después del MVP** | ⏳ | |

## 12. Gemini (GEM)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| GEM-01 | A Gemini se le manda **solo el título y la descripción**; nunca el nombre ni el correo del usuario | 🔨 | |
| GEM-02 | Gemini responde en **4 segundos como máximo**; si falla o tarda más, la prioridad es **`MEDIA`** | 🔨 | P4 |
| GEM-03 | Solo se acepta **una de 4 palabras** (`BAJA`, `MEDIA`, `ALTA`, `CRITICA`); cualquier otra respuesta se ignora y queda `MEDIA` | 🔨 | P4 |
| GEM-04 | **El folio nunca falla por culpa de Gemini** | 🔨 | P4 |
| GEM-05 | La llave de Gemini vive en una **variable de entorno**; jamás en el repositorio | 🔨 | |
| GEM-06 | La prioridad de Gemini es **una sugerencia**: el Liberador la confirma o la ajusta al liberar | 🔨 | |

## 13. Categorías y administración (CAT / ADM)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| CAT-01 | Las categorías **no se borran**: se desactivan | ✅ | |
| CAT-02 | Solo el Admin crea, edita y desactiva categorías | 🔨 | |
| CAT-03 | Una categoría desactivada **no se puede elegir** para folios nuevos ni al corregir; los folios que ya la tenían la conservan | 🔨 | |
| CAT-04 | Catálogo inicial: Hardware, Software, Red, Accesos y Otro | ✅ | |
| ADM-01 | El Admin ve las **gráficas** de la sección 17 | 🔨 | |
| ADM-02 | El Admin puede **cancelar** un folio desde cualquier estatus 101 a 106, con motivo obligatorio | 🔨 | T14 |
| ADM-03 | El Admin puede **reasignar** Liberador (en 103) y agente (en 104 o 105) | 🔨 | T15, T16 |
| ADM-04 | El Admin puede **asignar** un folio que quedó en 101 | 🔨 | |

## 14. Historial y auditoría (HIS)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| HIS-01 | El historial **solo se agrega**; nunca se edita ni se borra (en el trackeo, lo único que se modifica es **cerrar** la fila activa) | 🔨 | |
| HIS-02 | Cada fila guarda **quién**, **qué acción**, **de qué a qué** y **cuándo**. El **motivo** vive en el detalle del folio (último rechazo, cancelación) y en un comentario visible | 🔨 | P10 |
| HIS-03 | Las acciones automáticas (cierre a 3 días, cancelación a 7, asignación de revisor) las firma el usuario **`sistema`**, que está **bloqueado** y no puede iniciar sesión | 🔨 | T11, T13 |
| HIS-04 | Quien ve el folio ve su historial, **sin** los comentarios internos | 🔨 | |
| HIS-05 | Los valores largos (como una descripción) se guardan **completos** en el historial. El trackeo guarda pasos; los cambios de título, descripción, categoría y prioridad quedan en la tabla `folioCambios` (misma transacción) | 🔨 | |

## 14b. Trackeo del folio (TRK)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| TRK-01 | Cada folio tiene su **propio** `idBpmManager`, creado junto con el folio; nunca se comparte | ⏳ | FLU-10 |
| TRK-02 | Filtrar el trackeo por `idBpmManager` entrega el **historial completo**: estatus, responsable, fechas y quién hizo el cambio | ⏳ | |
| TRK-03 | En todo momento hay **una sola fila activa** por folio (`activo = 1`): el estatus actual. Las demás quedan en 0 | ⏳ | |
| TRK-04 | Al cambiar de estatus se **cierra** la fila activa (fecha de fin, `activo = 0`) y se **abre** otra, en la **misma transacción** que actualiza el folio | ⏳ | HIS-01 |
| TRK-05 | Una reasignación (revisor o agente) es **otra fila del mismo estatus**, con el nuevo responsable | ⏳ | AGE |
| TRK-06 | Los pasos automáticos los firma el usuario `sistema` | ⏳ | HIS-03 |
| TRK-07 | Las **pausas del SLA** se calculan con las filas cuyo estatus tiene el reloj en `PAUSADO` | ⏳ | SLA |

## 15. Seguridad y datos (SEG)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| SEG-01 | Todas las fechas se guardan en **UTC**; el front las muestra en hora local | ✅ | |
| SEG-02 | Todo texto que escribe un usuario se muestra con `textContent`, **nunca con `innerHTML`** (evita XSS) | 🔨 | |
| SEG-03 | Los **secretos** (contraseñas, `JWT_SECRET`, llaves) viven **solo en variables de entorno** | ✅ | |
| SEG-04 | **CORS** solo permite los orígenes de `FRONTEND_URL` | ✅ | |
| SEG-05 | Las listas pagian con **máximo 50** por página; el orden solo acepta campos de una lista fija; la búsqueda escapa `%` y `_` | 🔨 | |
| SEG-06 | Los errores se devuelven siempre en el **mismo formato** (`ProblemDetail`) | ✅ | |
| SEG-07 | La base de datos usa un usuario **sin permisos de administrador** (solo sobre su propia base) | ✅ | |

## 16. Concurrencia y tareas automáticas (AUTO)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| AUTO-01 | Si dos personas cambian el mismo folio a la vez, **gana la primera** y la segunda recibe `409` (bloqueo optimista con una columna `version`) | 🔨 | P15 |
| AUTO-02 | Hay **una tarea diaria a las 6:00, hora de México** (America/Mexico_City): cierra los resueltos con 3 días y cancela los rechazados con 7 | 🔨 | P14, P7 |
| AUTO-03 | Las tareas usan `UPDATE ... WHERE estatus = X`, así que **repetirlas no hace daño** | 🔨 | |
| AUTO-04 | La misma tarea **reintenta asignar** los folios que quedaron en 101 sin revisor | 🔨 | P29 |
| AUTO-05 | Con las tareas diarias, un cierre o cancelación puede tardar **hasta un día de retraso**; es aceptable | 🔨 | |

## 17. Métricas del Admin (MET)

| ID | Regla | Estado | Ref. |
| --- | --- | --- | --- |
| MET-01 | Solo el **Admin** ve las métricas | 🔨 | |
| MET-02 | Se muestran: **folios por estatus**, **creados por día** (últimos 30), **% de cumplimiento de SLA**, **tiempo promedio de resolución**, **carga por persona**, **vencidos**, **estancados** (más de 4 h en la bandeja) y **con responsable de vacaciones** | 🔨 | |
| MET-03 | Los números salen de consultas a la base de datos; no se guardan precalculados | 🔨 | |

## 18. Fuera del alcance (lo que NO se hace en esta versión)

Excel · adjuntos · notificaciones dentro de la app · "recordar este equipo" · inicio de sesión con Google (SSO) · reportes PDF · que el solicitante retire un folio ya enviado.
Si sobra tiempo, se evalúan en este orden: reportes PDF, aviso de SLA por vencer, adjuntos.

---

## 19. Bitácora de decisiones

| Fecha | Decisión | Quién |
| --- | --- | --- |
| 2026-11-27 | Estatus con códigos **101 a 108** y los nombres de la leyenda del diagrama | Diego |
| 2026-11-28 | El **103 es la bandeja del Liberador**; liberar incluye asignar agente | Diego |
| 2026-11-28 | Reparto al Liberador con **menos folios activos**, sin el creador; vuelve al **mismo Liberador** tras corregir | Diego |
| 2026-11-28 | **Vacaciones** con una bandera en la base de datos que maneja el Admin | Diego |
| 2026-11-28 | **Liberar siempre asigna agente** | Diego |
| 2026-11-28 | El Admin tiene **todos los permisos**, ve folios, estatus y gráficas de rendimiento | Diego |
| 2026-11-28 | El solicitante **no puede retirar** su folio enviado; solo descartarlo al escribirlo | Diego |
| 2026-11-28 | **El Liberador reasigna agentes**; el Admin supervisa | Diego |
| 2026-11-28 | **Correos de trabajo** para el solicitante y para el personal | Diego |
| 2026-11-28 | Todas las reglas deben quedar **escritas en documentos** | Diego |
| 2026-11-28 | Antes de programar se **ajusta la base de datos** (nombres y campos) | Diego |
| 2026-11-28 | "Vencido" se calcula al listar; las tareas diarias corren a las 6:00 hora de México | Propuesta de Claude, pendiente de confirmar |
| 2026-11-29 | Las claves de prioridad van en español (`CRITICA`, `ALTA`, `MEDIA`, `BAJA`); Gemini responde con esas palabras. `docTicketDetalle` aprobada; los campos nuevos (y los adjuntos) se agregan **sobre la marcha** con migraciones aditivas | Diego |
| 2026-11-29 | El trackeo **no guarda el motivo** (va en `docTicketDetalle`: `motivoRechazo`, `motivoCancelacion`); **fechas al final** de cada tabla; la bandera se llama `activo` | Diego |
| 2026-11-28 | `docGeneral` no lleva `cambioEstatusEn` ni `terminadoEn`: esas fechas salen del trackeo | Diego |
| 2026-11-28 | Se quita `prefijoFolio` de `flujos`: con un solo flujo no aporta | Diego |
| 2026-11-28 | La base de datos va en **español y camelCase**; llaves con `id` + nombre; fechas con sufijo `En`; booleanos sin prefijo | Diego |
| 2026-11-28 | Tabla de usuarios con `numeroUsuario`, nombres y apellidos separados, `bloqueado` y teléfono | Diego, en revisión |
| 2026-11-28 | La columna del permiso se llama **`rol`** (no `puesto`); la contraseña se guarda en **`passHash`** | Diego |
| 2026-11-28 | **Vacaciones en una tabla aparte** (`vacaciones`) con la llave a `idUsuario` y la bandera; ya no es una columna de `usuarios` | Diego |
| 2026-11-28 | **Idioma mixto:** lo de negocio en español, lo técnico en inglés | Diego, por confirmar el alcance |
| 2026-11-28 | **El login se queda con el correo.** El `numeroUsuario` se respeta como identificador y **empieza en 4001** | Diego |
| 2026-11-28 | Los **roles van en español**: `SOLICITANTE`, `LIBERADOR`, `AGENTE`, `ADMINISTRADOR` | Diego |
| 2026-11-28 | Idioma **confirmado:** negocio en español, cosas técnicas en inglés | Diego |
| 2026-11-28 | **`usuariosBloqueados` es un atajo** (una **vista**) que muestra la misma información que `usuarios`; los datos del bloqueo viven en `usuarios` (`bloqueado` y sus detalles) | Diego |
| 2026-11-28 | Se generaliza: tabla **`flujos`** (0 = todos, 1 = solicitudTicket, con banderas), tabla **`estatus`** con descripción detallada y tabla **`docGeneral`** con todos los folios de todos los flujos | Diego, en revisión |
| 2026-11-28 | **`vacaciones`** como tabla de **periodos** (inicio, fin y quién), con la bandera `activa` | Diego (aprobado) |
| 2026-11-28 | Las **banderas** del flujo van como **columnas booleanas** en `flujos` | Diego |
| 2026-11-28 | `docGeneral` lleva **lo más importante** del folio; **toda** la información va en **`docTicketDetalle`**, con llave foránea al folio | Diego |
| 2026-11-28 | Los estatus del **flujo 1 (folios) usan el rango 100 a 199**; el flujo 2 usaría 200 a 299 | Diego |
| 2026-11-28 | **Siempre se maneja como "folio"** | Diego |
| 2026-11-28 | `docTicketDetalle`: no se guardan el motivo del rechazo, la pausa acumulada ni el cumplimiento del SLA (se obtienen del trackeo y de las fechas); el revisor sí se guarda | Delegado por Diego («lo que sea mejor para el sistema»), probado en base temporal |
| 2026-11-28 | `docGeneral` lleva `idBpmManager` (llave foránea única); el trackeo vive en `bpmInstanceTracker` con llave propia, varias filas por folio y una sola activa | Diego (idea) y probado en base temporal; nombres y llaves por confirmar |
| 2026-11-28 | **Orden de los documentos:** un solo lugar para cada cosa (ver `docs/README.md`); lo repetido o desactualizado se elimina | Diego |
