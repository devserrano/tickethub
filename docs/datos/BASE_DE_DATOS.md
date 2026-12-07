# Base de datos de TicketHub (diseño en curso)

Se diseña **tabla por tabla, contigo**: tú propones cómo quieres cada tabla; yo la reviso contra `../negocio/REGLAS_DE_NEGOCIO.md` y te digo qué falta, qué sobra y cómo se relaciona. Lo que se aprueba queda aquí.
La base que existe hoy (migraciones V1 y V2) es **provisional**: tiene los nombres viejos en inglés y se reescribe cuando termine este diseño.

## 1. Convenciones (decididas el 28 de noviembre)

| Convención | Decisión |
| --- | --- |
| Idioma | **Mixto:** lo de **negocio** en español (`usuarios`, `nombres`, `apellidoPaterno`, `rol`, `vacaciones`...) y lo puramente **técnico** en inglés (`passHash`, `version`, `tokenHash`) ✅ |
| Notación | **camelCase** (`apellidoPaterno`, `creadoEn`) |
| Nombres de tablas | Plural en español, también camelCase (`usuarios`, `usuariosBloqueados`) |
| Llave primaria | `id` + nombre de la entidad: `idUsuario` |
| Llaves foráneas | `id` + el papel: `idCreador`, `idRevisor`, `idAgente`, `idCategoria`, `idAdministrador` |
| Fechas de registro | Sufijo **`En`**: `creadoEn`, `actualizadoEn` |
| Orden de columnas | Llaves primero, luego los datos y las banderas, y **las fechas al final** (decidido por Diego) |
| Booleanos | **Sin prefijo**: `activa`, `activo` |
| Valores de lista (roles, estatus) | En español y en mayúsculas: `SOLICITANTE`, `LIBERADOR`, `AGENTE`, `ADMINISTRADOR` |
| Acentos y eñe | **Sin ellos** en los nombres (`telefono`, `apellidoPaterno`) |
| Fechas | `DATETIME(6)`, siempre en **UTC** |
| Nombres de restricciones | Con prefijo: `uq` (único), `fk` (llave foránea), `ck` (validación), `ix` (índice). Ejemplo: `fkVacacionesUsuario` |

**Nota técnica:** para que Hibernate respete camelCase tal cual (y no lo convierta a `id_usuario`) se configura `spring.jpa.hibernate.naming.physical-strategy: org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl`. MySQL en Linux (Docker y Railway) distingue mayúsculas en los **nombres de tabla** (`usuarios` ≠ `Usuarios`): cada tabla debe escribirse siempre igual en los scripts y en el código. Las columnas no distinguen mayúsculas.

## 2. Estado de las tablas

| Tabla | Estado | Notas |
| --- | --- | --- |
| `usuarios` | ✅ aprobada | Incluye los datos del bloqueo (sección 3) |
| `usuariosBloqueados` | ✅ aprobada (vista) | Un atajo con los mismos datos de `usuarios`; no es una tabla (sección 5) |
| `vacaciones` | ✅ aprobada | Guarda **periodos** (inicio, fin y quién), con la bandera `activa` |
| `flujos` | ✅ aprobada | Catálogo de flujos, con 4 banderas y 5 parámetros (sección 6) |
| `estatus` | ✅ aprobada | Con su descripción detallada, su etiqueta para el solicitante y su reloj de SLA (sección 7) |
| `docGeneral` | ✅ aprobada | **Todos** los folios de todos los flujos, solo lo más importante (sección 8). Lleva `idBpmManager`, visible al consultarla |
| `docTicketDetalle` | ✅ aprobada | **Toda** la información del folio de `solicitudTicket`, 1 a 1 con `docGeneral` (sección 8) |
| `categorias` y `prioridades` | ✅ aprobadas | Catálogos, con las horas de SLA como datos (sección 8) |
| `comentarios` | ✅ aprobada | Comentarios del folio y los motivos visibles de rechazo, cancelación y reapertura (sección 8) |
| `bpmManager` | ✅ aprobada | Un registro por folio, con su `idFlujo`; es el ancla a la que apunta el trackeo (sección 8) |
| `bpmInstanceTracker` | ✅ aprobada | **Trackeo del folio**: una fila por cada paso (estatus, responsable, fechas) y una sola **activa** (sección 8) |
| `folioCambios` | ✅ aprobada | Cambios de título, descripción, categoría y prioridad después de crear el folio (sección 8d) |
| `bitacoraAdministrativa` | ✅ aprobada | Historial de bloqueos, bajas, desbloqueos y cambios de rol (sección 8c) |
| `tokensRecuperacion` | ✅ aprobada | Enlaces de recuperar contraseña: se guarda solo el hash, de un solo uso (sección 8b) |
| Correos (bandeja de salida) | ❌ no se crea (R10, se reabre si Diego lo pide) | |
| `adjuntos` | ✅ creada (migración V3) | Archivos de un folio, guardados en la base (sección 8e) |
| Notificaciones dentro de la app | ❌ fuera del alcance | No se crean |

## 3. `usuarios` ✅

| Columna | Tipo | Reglas | Notas |
| --- | --- | --- | --- |
| `idUsuario` | BIGINT PK, autoincremental | | Identificador interno; no cambia nunca |
| `numeroUsuario` | VARCHAR(20) NOT NULL **UNIQUE** | AUT-13 | Lo genera el sistema: **4000 + `idUsuario`** (el primero es 4001). No se usa para entrar |
| `nombres` | VARCHAR(80) NOT NULL | | Primer y segundo nombre |
| `apellidoPaterno` | VARCHAR(50) NOT NULL | | |
| `apellidoMaterno` | VARCHAR(50) NULL | | Opcional |
| `email` | VARCHAR(150) NOT NULL **UNIQUE** | AUT-02, AUT-12 | Minúsculas y sin espacios. **Con él se inicia sesión** |
| `telefono` | VARCHAR(20) NULL | | Opcional |
| `passHash` | VARCHAR(255) NOT NULL | AUT-03 | BCrypt |
| `rol` | VARCHAR(20) NOT NULL, con `CHECK` | ROL-01 | `SOLICITANTE`, `LIBERADOR`, `AGENTE` o `ADMINISTRADOR` |
| `bloqueado` | BOOLEAN NOT NULL DEFAULT FALSE | AUT-06, BLO-04 | `TRUE` = no puede entrar |
| `tipoBloqueo` | VARCHAR(10) NULL, con `CHECK` | BLO-02 | `BLOQUEO` (temporal) o `BAJA` (ya no está en la empresa) |
| `motivoBloqueo` | VARCHAR(500) NULL | BLO-02 | Obligatorio cuando está bloqueado |
| `bloqueadoEn` | DATETIME(6) NULL | BLO-03 | Cuándo se bloqueó |
| `idAdministradorBloqueo` | BIGINT NULL → `usuarios.idUsuario` | BLO-01, ROL-12 | Quién lo bloqueó |
| `creadoEn` | DATETIME(6) NOT NULL | SEG-01 | |
| `actualizadoEn` | DATETIME(6) NOT NULL | SEG-01 | |

**Coherencia garantizada por la base de datos** (`ckUsuariosBloqueoCoherente`, BLO-06): si `bloqueado = 0`, las cuatro columnas del bloqueo deben estar vacías; si `bloqueado = 1`, las cuatro deben tener valor. Nadie puede dejar un bloqueo a medias, ni con DBeaver.
Índices: únicos en `numeroUsuario` y en `email`; `ixUsuariosRolBloqueado` en `(rol, bloqueado)` para el reparto de folios.
Datos semilla: los 4 usuarios de prueba y el usuario **`sistema`**, que nace **bloqueado** (BLO-07).

**Cómo se genera `numeroUsuario`:** MySQL no permite una columna calculada a partir de una columna autoincremental, así que se asigna **al guardar**, en la misma transacción (como el número de folio): se inserta con un valor temporal y se actualiza a `4000 + idUsuario`.

## 4. `vacaciones` ✅

| Columna | Tipo | Reglas | Notas |
| --- | --- | --- | --- |
| `idVacacion` | BIGINT PK, autoincremental | | |
| `idUsuario` | BIGINT NOT NULL → `usuarios.idUsuario` | VAC-01 | Solo LIBERADOR y AGENTE (lo valida el servicio) |
| `activa` | BOOLEAN NOT NULL DEFAULT TRUE | VAC-01, VAC-02 | **La bandera:** `TRUE` = está de vacaciones ahora |
| `iniciaEn` | DATETIME(6) NOT NULL | VAC-07 | Cuándo se marcó |
| `terminaEn` | DATETIME(6) NULL | VAC-07 | Cuándo regresó (se llena al quitar la bandera) |
| `idAdministrador` | BIGINT NOT NULL → `usuarios.idUsuario` | ROL-12, VAC-07 | Quién la marcó |
| `creadoEn` | DATETIME(6) NOT NULL | | |

**Una sola vacación activa por usuario** a la vez. MySQL no tiene índices únicos parciales, así que se usa una columna calculada `activaUnica` (vale 1 si `activa`, y `NULL` si no) con un índice único sobre `(idUsuario, activaUnica)`: los `NULL` no cuentan como repetidos.
Un usuario está de vacaciones si tiene una fila con `activa = TRUE`.

**Vista `usuariosEnVacaciones`** (decidida el 29 de noviembre): atajo de solo lectura con quién está de vacaciones ahora (`idUsuario`, `numeroUsuario`, nombres y apellidos separados, `rol`, `iniciaEn`, `idAdministrador`), construida con `vacaciones` y `usuarios` donde `activa = TRUE`. No es tabla; se prueba junto con las demás vistas en la corrida completa.

## 5. `usuariosBloqueados` (vista) ✅

Es el **atajo** que pediste: una lista de los usuarios bloqueados con **la misma información** que `usuarios`. Como es una **vista** (una consulta guardada con nombre) y no una tabla, **no guarda nada por su cuenta**, y por eso **nunca puede contradecirse** con `usuarios`.

| Columna de la vista | De dónde sale |
| --- | --- |
| `idUsuario`, `numeroUsuario`, `email`, `rol` | `usuarios` |
| `nombres`, `apellidoPaterno`, `apellidoMaterno` | `usuarios`, **separados** (nunca juntos en una columna; si la pantalla necesita el nombre completo, lo arma la aplicación) |
| `tipo`, `motivo`, `bloqueadoEn` | `tipoBloqueo`, `motivoBloqueo`, `bloqueadoEn` |
| `idAdministrador`, `numeroAdministrador` | Quién bloqueó (`idAdministradorBloqueo` y su número de usuario) |

Solo muestra a quienes tienen `bloqueado = 1`. **No se escribe en ella**: para bloquear o desbloquear se actualiza `usuarios`.
El **historial** (bloqueos anteriores, quién desbloqueó y cuándo) lo guarda la **bitácora administrativa**.

## 6. `flujos` ✅

El catálogo de **flujos de trabajo**. Hoy hay uno (`solicitudTicket`), pero la base queda lista para más.

| Columna | Tipo | Notas |
| --- | --- | --- |
| `idFlujo` | SMALLINT PK, **sin autoincremento** | Los ids se asignan a mano: `0` = todos, `1` = solicitudTicket |
| `clave` | VARCHAR(30) NOT NULL **UNIQUE** | Nombre técnico: `todos`, `solicitudTicket` |
| `nombre` | VARCHAR(60) NOT NULL | Lo que ve el usuario ("Solicitud de folio") |
| `descripcion` | VARCHAR(255) NULL | |
| `activo` | BOOLEAN NOT NULL DEFAULT TRUE | |
| **Banderas** (booleanas) | BOOLEAN NOT NULL | Ver abajo |
| **Parámetros** (números) | TINYINT UNSIGNED NOT NULL | Ver abajo |
| `creadoEn`, `actualizadoEn` | DATETIME(6) NOT NULL | |

**Banderas booleanas** (propuesta de partida; todas nacen en verdadero):

| Columna | Qué cambia si está apagada | Regla |
| --- | --- | --- |
| `usaGemini` | La prioridad nace en `MEDIUM` sin llamar a Gemini | GEM-01 a GEM-06 |
| `permiteReapertura` | El solicitante no puede reabrir un folio resuelto | CIE-03 |
| `cierreAutomatico` | Un folio resuelto no se cierra solo | CIE-02 |
| `cancelacionAutomatica` | Un folio rechazado no se cancela solo | REV-10 |

**Parámetros numéricos** (los números que las reglas ya usan y hoy están escritos en el código):

| Columna | Valor inicial | Regla |
| --- | --- | --- |
| `geminiSegundosMax` | 4 | GEM-02 |
| `diasParaCorregir` | 7 | REV-10 |
| `diasParaConfirmar` | 3 | CIE-02 |
| `diasParaReabrir` | 3 | CIE-03 |
| `reaperturasMaximas` | 3 | CIE-03 |

**Cuidado con las banderas:** cada bandera que se agrega **obliga a programar y probar los dos casos** (encendida y apagada). Por eso arrancamos con pocas. Si una bandera está apagada, los parámetros que dependen de ella (por ejemplo, `reaperturasMaximas` sin `permiteReapertura`) simplemente no se usan.
Datos semilla: la fila **0 "todos"** (solo una etiqueta; sus banderas no se usan) y la fila **1 "solicitudTicket"**.

## 7. `estatus` ✅

| Columna | Tipo | Notas |
| --- | --- | --- |
| `idEstatus` | SMALLINT PK | Del flujo 1: **100 a 199** (hoy 101 a 108) |
| `idFlujo` | SMALLINT NOT NULL → `flujos.idFlujo` | A qué flujo pertenece; **0 = vale para todos**. **Sin valor por omisión**: hay que indicarlo siempre |
| `nombre` | VARCHAR(40) NOT NULL | "Folio en revisión" |
| `descripcion` | VARCHAR(255) NOT NULL | **El significado, más detallado** |
| `etiquetaSolicitante` | VARCHAR(40) NOT NULL | Lo que ve el solicitante ("Esperando tu respuesta") |
| `esFinal` | BOOLEAN NOT NULL DEFAULT FALSE | 107 y 108 |
| `relojSla` | VARCHAR(10) NOT NULL, con `CHECK` | `CORRE`, `PAUSADO` o `DETENIDO` |

**Rango de ids por flujo** (candado `ckEstatusRango`: `idEstatus DIV 100 = idFlujo`):

| Flujo | Ids de estatus |
| --- | --- |
| 0 (compartidos por todos) | 0 a 99 |
| 1 (`solicitudTicket`) | **100 a 199** |
| 2 (el siguiente flujo) | 200 a 299 |

Etiquetas para el solicitante y reloj de SLA (aprobados):

| Id | `etiquetaSolicitante` | `relojSla` | `esFinal` |
| --- | --- | --- | --- |
| 101 | Enviado | CORRE | no |
| 102 | Necesita tu corrección | PAUSADO | no |
| 103 | En revisión | CORRE | no |
| 104 | En atención | CORRE | no |
| 105 | Esperando tu respuesta | PAUSADO | no |
| 106 | Resuelto, confírmalo | DETENIDO | no |
| 107 | Cerrado | DETENIDO | **sí** |
| 108 | Cancelado | DETENIDO | **sí** |

Los estatus también estarán como enum en el código: una **prueba automática compara el enum con esta tabla** para que nunca se desfasen. El rango 0 a 99 (estatus compartidos) queda reservado, sin ninguno por ahora.

Los textos de `descripcion` (sin números de días, porque esos viven en `flujos`):

| Id | Nombre | Descripción |
| --- | --- | --- |
| 101 | Folio en revisión | El folio ya se creó (tiene número y SLA) y está por llegar a la bandeja de un Liberador. Dura un instante, salvo que no haya Liberador disponible |
| 102 | Folio rechazado | El Liberador rechazó el folio y pidió una corrección. El solicitante debe corregirlo dentro del plazo del flujo; el SLA está en pausa |
| 103 | En liberación | El folio está en la bandeja de un Liberador, que lo revisa para rechazarlo, cancelarlo o liberarlo y asignarle un agente |
| 104 | En proceso | Un agente tiene asignado el folio y trabaja en él. El SLA corre |
| 105 | En espera de información | El agente pidió datos al solicitante y espera su respuesta. El SLA está en pausa |
| 106 | Resuelto | El agente dio la solución. El solicitante puede confirmarla o reabrir el folio dentro del plazo; si no responde, se cierra solo |
| 107 | Cerrado | El folio terminó: el solicitante confirmó la solución o venció el plazo sin respuesta. Ya no admite cambios |
| 108 | Cancelado | El folio terminó sin resolverse: lo canceló el Liberador o el Administrador, o venció el plazo para corregirlo. Ya no admite cambios |

## 8. `docGeneral` ✅ y `docTicketDetalle` (borradores)

**Criterio para repartir los datos:** en `docGeneral` va **lo necesario para listar, filtrar y ordenar los folios de cualquier flujo**; en `docTicketDetalle`, **todo lo demás** del folio.

### `docGeneral`: lo más importante del folio

| Columna | Tipo | Notas |
| --- | --- | --- |
| `idFolio` | BIGINT PK, autoincremental | El número del folio. El visible es `TH-` + el número con ceros (`TH-0001`): se arma en las vistas y **no se guarda aparte** |
| `idFlujo` | SMALLINT NOT NULL → `flujos.idFlujo` | `CHECK (idFlujo > 0)`: un folio **no puede** ser del flujo 0 |
| `idEstatus` | SMALLINT NOT NULL → `estatus.idEstatus` | El significado se **consulta** en `estatus`, no se copia. `CHECK`: el estatus debe ser del flujo del folio (o compartido) |
| `titulo` | VARCHAR(120) NOT NULL | Lo que llena el usuario; sirve para listar y buscar |
| `idCreador` | BIGINT NOT NULL → `usuarios.idUsuario` | |
| `version` | BIGINT NOT NULL DEFAULT 0 | Bloqueo optimista (`409` si dos personas lo cambian a la vez) |
| `idBpmManager` | BIGINT NOT NULL **UNIQUE** → `bpmManager.idBpmManager` | Cada folio nace con el suyo, nuevo; dos folios **no** pueden compartirlo |
| `creadoEn` | DATETIME(6) NOT NULL | |
| `actualizadoEn` | DATETIME(6) NOT NULL | |

Índices: `(idFlujo, idEstatus)` e `(idCreador)`.

**Sin `cambioEstatusEn` ni `terminadoEn`** (decisión de Diego): esas fechas viven en el trackeo (`iniciaEn` de la fila activa y de la fila del estatus final). Los folios estancados y las tareas diarias las consultan ahí, con el índice `(activo, idEstatus, idUsuarioAsignado)`. `idEstatus` se queda aquí para listar rápido y se escribe **en la misma transacción** que el trackeo.

**La vista `vistaFolios`** es el atajo para **mostrar** el folio: arma el **folio** (`TH-0001`), el **`idBpmManager`**, el **nombre del flujo**, el **nombre y el significado del estatus**, el título, el **creador** (`numeroUsuario`, nombres y apellidos **separados**) y **las fechas**. Así el significado vive en un solo lugar y nunca se desactualiza.

### `bpmManager` y `bpmInstanceTracker`: el trackeo del folio (borrador)

**Tu idea** (cada folio con su `idBpmManager`; una tabla que, filtrada por ese id, trae el historial con fechas, estatus, responsable y la bandera `active`; al cambiar de estatus se guarda lo anterior) **es buena y se adopta**. Solo se corrige **una llave**: si `idBpmManager` fuera la llave primaria del tracker, solo cabría **una fila** por folio (la prueba lo rechazó: `Duplicate entry '1' for key 'PRIMARY'`). Por eso:

| Tabla | Para qué | Columnas |
| --- | --- | --- |
| `bpmManager` ✅ | Un registro por folio; es a lo que apuntan `docGeneral` (1 a 1) y el tracker (1 a muchas) | `idBpmManager` BIGINT PK autoincremental · `idFlujo` SMALLINT NOT NULL → `flujos` (`CHECK > 0`) · `creadoEn` · `UNIQUE (idBpmManager, idFlujo)` |
| `bpmInstanceTracker` | **Una fila por paso** del folio | `idTracker` BIGINT PK · `idBpmManager` FK (no único: muchas filas) · `idFlujo` (llaves compuestas con `bpmManager` y `estatus`, R12) · `idEstatus` FK · `idUsuarioAsignado` FK NULL · `idUsuarioActor` FK (quién la hizo; `sistema` en las automáticas) · `accionEntrada` (qué acción lo trajo, p. ej. `REJECT`) · `activo` BOOLEAN · `iniciaEn` · `terminaEn` NULL. **Sin motivo** (decisión de Diego): vive en el detalle |

**`idFlujo` en `bpmManager`** (decisión de Diego): para no contradecirse con `docGeneral.idFlujo`, `docGeneral` apunta a `bpmManager` con una **llave foránea compuesta** `(idBpmManager, idFlujo)`. Un folio del flujo 1 **no puede** quedar ligado a un manager del flujo 2.

Garantías de la base: **una sola fila activa por folio** (`UNIQUE (idBpmManager, activoUnico)` con columna generada) · `CHECK`: activa ⇔ sin `terminaEn` · fin ≥ inicio · índices `(idBpmManager, iniciaEn)` para el historial y `(activo, idEstatus, idUsuarioAsignado)` para las bandejas. Un cambio de estatus es **una transacción**: cierra la fila activa (`activo = 0`, `terminaEn`), abre la nueva y actualiza `docGeneral.idEstatus`.

### `docTicketDetalle`: toda la información del folio de `solicitudTicket` (borrador probado)

Relación **1 a 1** con `docGeneral`: su llave primaria **es** la llave foránea `idFolio`. Criterio: **cada dato en un solo lugar y nada que se pueda calcular se guarda.**

| Columna | Tipo | Notas |
| --- | --- | --- |
| `idFolio` | BIGINT PK → `docGeneral.idFolio` | 1 a 1 |
| `descripcion` | VARCHAR(5000) NOT NULL | Lo llena el solicitante (TIC-01). La base **no** valida que no esté vacía: lo hace la aplicación |
| `idCategoria` | SMALLINT NOT NULL → `categorias` | Lo elige el solicitante. Que esté **activa** lo valida la aplicación |
| `idPrioridad` | SMALLINT NULL → `prioridades` | Vacía en el paso 1 de la creación (TIC-08); luego la pone Gemini y la confirma el Liberador |
| `origenPrioridad` | VARCHAR(10) NULL | `GEMINI`, `OMISION` o `LIBERADOR`. `CHECK`: **ambas vacías o ambas llenas** |
| `idRevisor` | BIGINT NULL → `usuarios` | El Liberador de la bandeja. Se queda aquí porque debe **volver al mismo** Liberador tras un rechazo y porque define quién puede reasignar al agente |
| `idAgente` | BIGINT NULL → `usuarios` | Lo pone el Liberador al liberar |
| `solucion` | VARCHAR(2000) NULL | La escribe el agente al resolver |
| `motivoRechazo` | VARCHAR(500) NULL | El del **último** rechazo (REJECT). Si se rechaza otra vez, se reemplaza |
| `motivoCancelacion` | VARCHAR(500) NULL | El de `CANCEL_REVIEW` o `ADMIN_CANCEL`. Es definitivo: el folio queda cancelado |
| `reaperturas` | TINYINT UNSIGNED NOT NULL DEFAULT 0 | El máximo vive en `flujos.reaperturasMaximas` |
| `limiteRespuestaEn`, `limiteResolucionEn` | DATETIME(6) NULL | Se calculan con la prioridad; en 102 y 105 se **recorren** lo que dura la pausa. `CHECK`: resolución ≥ respuesta |
| `primeraRespuestaEn`, `resueltoEn` | DATETIME(6) NULL | Hechos del SLA |

**Sobre los motivos** (decisión de Diego: no van en el trackeo): como el detalle guarda solo el **último** rechazo, los anteriores no quedan en las tablas del folio. Propuesta: cada rechazo, cancelación o reapertura **genera un comentario visible** con su motivo (se define en la tabla de comentarios), y así el historial de motivos se conserva. El motivo de la **reapertura** (CIE-03) también viaja por ese comentario.

**Lo que NO se guarda** (y por qué): la **pausa acumulada** (las fechas límite ya vienen recorridas y las horas de pausa salen del trackeo, TRK-07), **si cumplió el SLA** y **si está vencido** (se calculan en la vista comparando fechas). Así no pueden quedar desactualizados.

Índices: `(idAgente)`, `(idRevisor)`, `(limiteResolucionEn)`.

**Catálogos** (borrador probado):

| Tabla | Columnas |
| --- | --- |
| `categorias` | `idCategoria` SMALLINT PK autoincremental · `nombre` UNIQUE · `descripcion` NULL · `activa` (por omisión verdadera) |
| `prioridades` | `idPrioridad` SMALLINT PK (sin autoincremento) · `clave` UNIQUE · `nombre` · `horasRespuesta` · `horasResolucion` · `CHECK` resolución ≥ respuesta. Semilla: Crítica 1/4 · Alta 4/24 · Media 8/72 · Baja 24/120 |

**La vista `vistaFoliosSolicitudTicket`** une folio, detalle, catálogos y el `numeroUsuario` del revisor y del agente, y calcula `cumplioRespuesta`, `cumplioResolucion` y `vencido`.

### `comentarios`: la conversación del folio ✅

Cuelga de `idFolio` (FLU-06), así que sirve a **todos los flujos**. **Solo se agrega**: no se edita ni se borra (no lleva `actualizadoEn`).

| Columna | Tipo | Notas |
| --- | --- | --- |
| `idComentario` | BIGINT PK, autoincremental | |
| `idFolio` | BIGINT NOT NULL → `docGeneral.idFolio` | |
| `idAutor` | BIGINT NOT NULL → `usuarios.idUsuario` | `sistema` firma los automáticos (p. ej. cancelación a los 7 días) |
| `texto` | VARCHAR(2000) NOT NULL | COM-03. `CHECK`: no vacío ni solo espacios |
| `interno` | BOOLEAN NOT NULL DEFAULT FALSE | COM-02: `TRUE` = solo lo ve el personal |
| `accion` | VARCHAR(30) NULL, con `CHECK` | Si el comentario es el **motivo** de una acción: `REJECT`, `CANCEL`, `REOPEN`, `REQUEST_INFO`, `RESPOND` o `RESOLVE`. `NULL` = comentario libre |
| `creadoEn` | DATETIME(6) NOT NULL | Al final, como el resto |

Garantías de la base: texto de 1 a 2000 caracteres · acción solo de la lista · **un comentario con `accion` nunca es interno** (los motivos los ve el solicitante) · folio y autor deben existir · no se puede borrar un folio con comentarios. Índice `(idFolio, creadoEn)` para mostrar la conversación en orden.

**Cómo se resuelve:** el detalle guarda solo el **último** motivo de rechazo; cada rechazo, cancelación o reapertura **además** crea un comentario con `accion`, y así **todos** los motivos quedan. Quien las **escribe** (solicitante en `REOPEN` y `RESPOND`, personal en el resto) se sabe por `idAutor`.

**Lo que decide el código, no la tabla** (la tabla no puede saberlo): COM-01 (nada en 107 y 108), COM-02 (`403` si un solicitante manda interno), COM-04 (quien comenta debe ver el folio), COM-06 (los internos no salen en correos). El comentario y el cambio de estatus van en la **misma transacción**.

## 8b. `tokensRecuperacion`: recuperar contraseña ✅

AUT-08: responde siempre `200`, el enlace es de **un solo uso**, vence a los **30 minutos** y el token se guarda **como hash**. El token real solo viaja en el correo; en la base queda su **SHA-256** (si alguien ve la base, no puede usar los enlaces).

| Columna | Tipo | Notas |
| --- | --- | --- |
| `idToken` | BIGINT PK, autoincremental | |
| `idUsuario` | BIGINT NOT NULL → `usuarios.idUsuario` | |
| `tokenHash` | CHAR(64) NOT NULL **UNIQUE** | SHA-256 en hexadecimal; `CHECK`: mide exactamente 64 |
| `creadoEn` | DATETIME(6) NOT NULL | |
| `venceEn` | DATETIME(6) NOT NULL | `creadoEn` + 30 min; `CHECK`: posterior a `creadoEn` |
| `usadoEn` | DATETIME(6) NULL | `NULL` = sin usar; `CHECK`: no anterior a `creadoEn` |

Índice `(idUsuario, creadoEn)`. **Vigente** = `usadoEn IS NULL AND venceEn > ahora (UTC)`; no se guarda una bandera aparte (se calcula). No se borran: quedan como historial de solicitudes.

**Lo que decide el código:** al pedir uno nuevo, marcar como usados los anteriores del usuario (así solo hay un enlace vivo); al cambiar la contraseña, marcarlo usado **en la misma transacción**; responder `200` aunque el correo no exista; un usuario **bloqueado** no recibe enlace; límite de peticiones por correo para que no se use para mandar spam.

## 8c. `bitacoraAdministrativa`: quién hizo qué a un usuario ✅

`usuarios` guarda solo el **bloqueo vigente**; al desbloquear se limpia (BLO-06). Esta tabla guarda el **historial** (BLO-03, ROL-12) y los cambios de rol, que en `usuarios` se sobrescriben. **Solo se agrega.** Las vacaciones **no** entran: ya tienen su historial en `vacaciones`.

| Columna | Tipo | Notas |
| --- | --- | --- |
| `idBitacora` | BIGINT PK, autoincremental | |
| `idAdministrador` | BIGINT NOT NULL → `usuarios` | Quién lo hizo |
| `idUsuarioAfectado` | BIGINT NOT NULL → `usuarios` | A quién |
| `accion` | VARCHAR(15) NOT NULL, con `CHECK` | `BLOQUEO`, `BAJA`, `DESBLOQUEO` o `CAMBIO_ROL` |
| `rolAnterior` | VARCHAR(20) NULL | Solo en `CAMBIO_ROL` |
| `rolNuevo` | VARCHAR(20) NULL | Solo en `CAMBIO_ROL`; distinto del anterior |
| `motivo` | VARCHAR(500) NULL | **Obligatorio** en `BLOQUEO` y `BAJA` (BLO-02); opcional en las demás |
| `creadoEn` | DATETIME(6) NOT NULL | |

Garantías de la base (`ckBitacoraCoherente`): bloqueo o baja sin motivo, o con roles, se rechaza · cambio de rol sin los dos roles o al mismo rol se rechaza · **el administrador no puede ser el afectado** (ROL-03) · acción y roles solo de la lista. Índices `(idUsuarioAfectado, creadoEn)` e `(idAdministrador, creadoEn)`.

**Lo que decide el código:** escribir la fila **en la misma transacción** que el cambio en `usuarios`; ROL-04 (siempre queda un Admin activo) y que solo el Admin lo hace.

## 8d. `folioCambios`: qué campo cambió y de qué a qué ✅

El trackeo guarda **pasos**; si el solicitante corrige la descripción al reenviar, o el Liberador cambia la prioridad, el valor viejo se **sobrescribe** en `docTicketDetalle`. Esta tabla lo conserva (HIS-05, pregunta 14). **Solo se agrega.**

| Columna | Tipo | Notas |
| --- | --- | --- |
| `idCambio` | BIGINT PK, autoincremental | |
| `idFolio` | BIGINT NOT NULL → `docGeneral` | |
| `idUsuario` | BIGINT NOT NULL → `usuarios` | Quién lo cambió (`sistema` si fue Gemini u omisión) |
| `campo` | VARCHAR(30) NOT NULL, con `CHECK` | `titulo`, `descripcion`, `idCategoria` o `idPrioridad` |
| `valorAnterior` | VARCHAR(5000) NULL | `NULL` la primera vez que se asigna (p. ej. la prioridad) |
| `valorNuevo` | VARCHAR(5000) NULL | `CHECK`: distinto del anterior |
| `creadoEn` | DATETIME(6) NOT NULL | |

Índice `(idFolio, creadoEn)`. 5000 cabe la descripción completa (HIS-05). **Lo que decide el código:** escribir la fila en la misma transacción que el cambio, y solo cuando el valor realmente cambia.

## 8e. `adjuntos`: archivos de un folio ✅

Agregada el **5 de diciembre** (migración `V3__adjuntos.sql`) porque el profesor exige guardar un archivo. **Solo se agrega**: un adjunto no se edita ni se borra. Se guarda **en la base** y no en disco, porque Railway no conserva archivos entre despliegues.

| Columna | Tipo | Notas |
| --- | --- | --- |
| `idAdjunto` | BIGINT PK, autoincremental | |
| `idFolio` | BIGINT NOT NULL → `docGeneral` | |
| `idUsuario` | BIGINT NOT NULL → `usuarios` | Quién lo subió |
| `nombreOriginal` | VARCHAR(150) NOT NULL | Ya limpio: sin carpetas ni caracteres de control. `CHECK` no vacío |
| `tipo` | VARCHAR(30) NOT NULL, con `CHECK` | `image/jpeg`, `image/png` o `application/pdf`. Lo detecta el servicio por el **contenido** |
| `tamano` | INT NOT NULL | `CHECK` entre 1 y 5 242 880 bytes (5 MB) |
| `contenido` | MEDIUMBLOB NOT NULL | El archivo |
| `creadoEn` | DATETIME(6) NOT NULL | |

Índice `(idFolio, creadoEn)`. **Lo que decide el código:** máximo 5 por folio, que el folio no esté cerrado ni cancelado, y que quien sube pueda ver el folio. La lista de adjuntos nunca carga el contenido (solo la descarga lo lee). Quien solo es solicitante ve «Soporte» en lugar del nombre del personal que subió un archivo.

## 9. Relaciones

```mermaid
erDiagram
    flujos ||--o{ estatus : "agrupa (idFlujo)"
    flujos ||--o{ docGeneral : "define (idFlujo)"
    estatus ||--o{ docGeneral : "está en (idEstatus)"
    usuarios ||--o{ docGeneral : "crea (idCreador)"
    docGeneral ||--o| docTicketDetalle : "su detalle (idFolio), 1 a 1"
    categorias ||--o{ docTicketDetalle : "clasifica (idCategoria)"
    prioridades ||--o{ docTicketDetalle : "urgencia (idPrioridad)"
    usuarios ||--o{ docTicketDetalle : "revisa (idRevisor)"
    usuarios ||--o{ docTicketDetalle : "atiende (idAgente)"
    docGeneral ||--|| bpmManager : "su trackeo (idBpmManager + idFlujo), 1 a 1"
    flujos ||--o{ bpmManager : "define (idFlujo)"
    bpmManager ||--o{ bpmInstanceTracker : "historial (idBpmManager)"
    estatus ||--o{ bpmInstanceTracker : "paso en (idEstatus)"
    usuarios ||--o{ bpmInstanceTracker : "asignado / actor"
    usuarios ||--o{ vacaciones : "tiene (idUsuario)"
    usuarios ||--o{ vacaciones : "registra (idAdministrador)"
    usuarios ||--o{ usuarios : "bloquea (idAdministradorBloqueo)"
    docGeneral ||--o{ comentarios : "tiene (idFolio)"
```

Lo que se desprende: **los comentarios y los correos cuelgan de `idFolio`**, así que sirven a **cualquier flujo** sin cambios. El **trackeo** (`bpmInstanceTracker`) sustituye a mi idea de "historial" para los **pasos**; los cambios de campos quedan por decidir (pregunta 14).

## 10. Lo que las demás tablas necesitan (ideas a revisar contigo)

No son diseños: son los datos que las reglas **exigen** que existan. Cuando toque cada tabla, tú propones y yo cruzo contra esta lista.

- **Detalle y catálogos:** ✅ definidos (sección 8).
- **Trackeo del folio:** ✅ definido (sección 8). Lo que **falta cubrir**: qué campo cambió, valor anterior y nuevo (texto largo), p. ej. prioridad, categoría o descripción; solo se agrega.
- **Comentarios:** autor, texto e indicador de interno.
- **Tokens de recuperación:** hash, vencimiento y cuándo se usó.
- **Correos:** a quién, qué plantilla, si salió o falló y cuántos intentos.
- **Bitácora administrativa:** quién cambió el rol de quién y quién **bloqueó o desbloqueó**, con tipo, motivo y fecha.

## 11. Prueba de los scripts (28 de noviembre)

El diseño se probó en una **base temporal** (ya borrada), **sin tocar la base real**: **22 comprobaciones, todas correctas**, con los mensajes reales de MySQL.

| Prueba | Resultado |
| --- | --- |
| Crear `usuarios`, la vista `usuariosBloqueados` y `vacaciones` con nombres camelCase | ✅ |
| Rol válido; rol inválido (`ADMIN`) | ✅ se acepta; lo rechaza (`ckUsuariosRol`) |
| Correo repetido | ✅ lo rechaza (`uqUsuariosEmail`) |
| La vista, al principio | ✅ vacía |
| Bloquear a un usuario (con tipo, motivo, fecha y administrador) | ✅ se acepta |
| La vista después de bloquear | ✅ muestra **1** usuario, con nombres y apellidos en columnas separadas y el número del administrador |
| `bloqueado = 1` **sin motivo** | ✅ lo rechaza (`ckUsuariosBloqueoCoherente`) |
| Un motivo escrito con `bloqueado = 0` | ✅ lo rechaza |
| Tipo de bloqueo inválido (`TEMPORAL`) | ✅ lo rechaza (`ckUsuariosTipoBloqueo`) |
| Administrador del bloqueo que no existe | ✅ la llave foránea lo rechaza |
| Desbloquear limpiando los datos | ✅ se acepta, y la vista vuelve a quedar **vacía** |
| Desbloquear **sin limpiar** los datos | ✅ lo rechaza (no deja un bloqueo a medias) |
| Segunda vacación **activa** del mismo usuario | ✅ la rechaza (`uqVacacionesUnaActiva`) |
| Quitar la bandera y crear otra vacación | ✅ se permite, y quedan **las 2 filas** (historial) |
| Vacación de un usuario que no existe | ✅ la llave foránea la rechaza |

**Segunda tanda: `flujos`, `estatus` y `docGeneral`** (21 comprobaciones, todas correctas):

| Prueba | Resultado |
| --- | --- |
| Crear las tres tablas y la vista de folios (entonces se llamaba `docGeneralDetalle`; hoy es `vistaFolios`) | ✅ |
| Insertar el flujo **0** con id manual | ✅ queda con id 0 |
| **Insertar el id 0 en una tabla con autoincremento** | ✅ **MySQL lo cambia a 1**: por eso `flujos` no lleva autoincremento |
| Clave de flujo repetida | ✅ la rechaza |
| Estatus de un flujo que no existe; reloj de SLA inválido | ✅ los rechaza |
| Estatus compartido por todos (flujo 0) | ✅ se acepta |
| Folio del flujo 1 | ✅ se acepta |
| **Folio con flujo 0 (todos)** | ✅ lo rechaza (`ckDocGeneralFlujoReal`) |
| Folio con estatus, flujo o creador que no existen | ✅ los rechaza |
| La vista | ✅ arma el folio `TH-0001`, trae el nombre del flujo, el estatus, su significado, lo que ve el solicitante y el creador |
| Cambiar el estatus | ✅ la vista lo refleja al instante |

**Tercera tanda: banderas, rangos de estatus y `docTicketDetalle`** (22 comprobaciones, todas correctas):

| Prueba | Resultado |
| --- | --- |
| Crear `flujos` con banderas booleanas, `docGeneral` con `BPM_MANAGER_ID`, `docTicketDetalle` y la vista `vistaFolios` | ✅ |
| Las banderas booleanas nacen en verdadero | ✅ |
| Estatus 201 en el flujo 2; estatus compartido 50 en el flujo 0 | ✅ se aceptan |
| **Estatus 202 declarado del flujo 1** (fuera de su rango) | ✅ lo rechaza (`ckEstatusRango`) |
| **Estatus 150 declarado del flujo 0** (fuera de su rango) | ✅ lo rechaza |
| Folio del flujo 1 con estatus 101, y con el compartido 50 | ✅ se aceptan |
| **Folio del flujo 1 con un estatus del flujo 2 (201)** | ✅ lo rechaza (`ckDocGeneralEstatusDelFlujo`) |
| Folio con flujo 0 | ✅ lo rechaza |
| `BPM_MANAGER_ID` vacío (versión anterior, ya sustituida) | ✅ se aceptaba |
| Detalle del folio (1 a 1) | ✅ se acepta |
| **Segundo detalle para el mismo folio** | ✅ lo rechaza (la llave primaria es el folio) |
| Detalle de un folio o un revisor que no existen | ✅ la llave foránea lo rechaza |
| La vista arma el folio `TH-0001` | ✅ |

**Cuarta tanda: trackeo del folio** (20 comprobaciones; 19 correctas y 1 con **mi error de conteo**: esperaba 4 filas y son 5, el recorrido es correcto):

| Prueba | Resultado |
| --- | --- |
| **Tu diseño literal** (`idBpmManager` como llave primaria del tracker), segunda fila del mismo folio | ✅ la rechaza → por eso el tracker lleva su propia llave |
| Segundo folio con el mismo `idBpmManager`; manager inexistente | ✅ los rechazan (`uqDocGeneralBpmManager`, llave foránea) |
| Segunda fila **activa** del mismo folio | ✅ la rechaza (`uqTrackerUnaActiva`) |
| Cerrar una fila y abrir la siguiente en una transacción | ✅ recorrido `101 → 103 → 102 → 103 → 104*` (`*` = activa) |
| Fila cerrada sin fecha de fin; activa con fecha de fin; fin anterior al inicio | ✅ las rechazan (`ckTrackerCoherente`, `ckTrackerFechas`) |
| Horas en estatus de **pausa** (SLA), sumadas con una unión a `estatus.relojSla` | ✅ 22.0 |
| Bandeja: activas por `(estatus, usuario asignado)` | ✅ |
| Estatus inexistente, usuario asignado inexistente y manager inexistente | ✅ los rechaza la **llave foránea** (repetidos con datos válidos en la quinta tanda; antes los había frenado un `CHECK` de mis datos de prueba) |

**Quinta tanda: `docTicketDetalle`, catálogos y vista** (28 comprobaciones, todas correctas):

| Prueba | Resultado |
| --- | --- |
| Crear `categorias`, `prioridades`, `docTicketDetalle` y la vista | ✅ |
| Detalle **sin prioridad** (paso 1 de la creación) | ✅ se acepta |
| Segundo detalle del mismo folio; folio, categoría, prioridad, revisor o agente inexistentes | ✅ los rechaza (llave primaria y llaves foráneas) |
| Prioridad sin origen; origen sin prioridad; origen `USUARIO` | ✅ los rechaza (`ckDetallePrioridadCoherente`, `ckDetalleOrigen`) |
| Límite de resolución anterior al de respuesta; reaperturas negativas; horas incoherentes en `prioridades`; categoría repetida | ✅ los rechaza |
| Descripción vacía | se **acepta**: la validación es de la aplicación (TIC-01) |
| Vista: `TH-0001`, revisor y agente por `numeroUsuario`, `vencido` pasa de 0 a 1 al vencer la fecha y vuelve a 0 en un estatus final, `cumplioRespuesta` correcto | ✅ |

**Sexta tanda: `idFlujo` en `bpmManager` y llave foránea compuesta** (todas correctas; una primera corrida marcó un fallo por **mi prueba**, que daba por hecho el id del manager, y se repitió con los ids reales):

| Prueba | Resultado |
| --- | --- |
| Manager del flujo 1; del flujo 0; de un flujo que no existe | ✅ se acepta; los otros dos se rechazan (`ckBpmManagerFlujoReal`, llave foránea) |
| Folio del flujo 1 con un manager del **flujo 2** | ✅ lo rechaza la llave foránea compuesta |
| Folio del flujo 2 con su manager; folio cuyo `idFlujo` se cambia sin cambiar el manager | ✅ se acepta; el cambio se rechaza |
| Otro folio con un manager ya usado; manager inexistente | ✅ los rechaza |

**Séptima tanda: `comentarios`** (13 comprobaciones, todas correctas, base temporal ya borrada): comentario normal, interno y con acción se aceptan · acción con interno (`ckComentariosAccionVisible`), acción inválida, texto vacío y solo espacios (`ckComentariosTexto`) se rechazan · 2000 caracteres se acepta; 2001 se rechaza (`Data too long`) · folio o autor inexistente (1452), sin fecha (1364) y borrar un folio con comentarios (1451) se rechazan · una consulta del solicitante (`interno = 0`) devuelve el comentario libre y el motivo, no la nota interna.

**Octava tanda: `tokensRecuperacion`** (8 comprobaciones, todas correctas, base temporal ya borrada): token válido y un segundo del mismo usuario se aceptan · hash repetido (1062), usuario inexistente (1452), vencimiento anterior a la creación, hash que no mide 64 y uso anterior a la creación se rechazan · marcar como usado se acepta · la consulta de vigentes devuelve solo el que no se ha usado. En la primera corrida dos pruebas "fallaron": un hash de 5 letras entró (CHAR lo rellena; se agregó `ckTokensRecuperacionHash`) y mi prueba apuntaba a un id que no existía.

**Novena tanda: `bitacoraAdministrativa`** (14 comprobaciones, todas correctas, base temporal ya borrada): bloqueo, baja, desbloqueo y cambio de rol válidos se aceptan · bloqueo sin motivo o con motivo en blanco, cambio de rol incompleto o al mismo rol, bloqueo con roles, acción o rol inválidos, administrador igual al afectado (`ckBitacoraNoSiMismo`) y usuarios inexistentes (1452) se rechazan · el historial del usuario sale en orden.

**Décima tanda: `folioCambios`** (7 comprobaciones, todas correctas, base temporal ya borrada): cambio de prioridad, descripción de 5000 caracteres y primera asignación (anterior vacío) se aceptan · valor igual al anterior, campo no permitido (`idCreador`) y folio o usuario inexistentes se rechazan.

**Corrida completa del esquema (29 de noviembre):** las 14 tablas y 4 vistas se crearon **juntas** en una base temporal (`ESQUEMA_BORRADOR.sql`) con la semilla (2 flujos, 8 estatus, 4 prioridades, 5 categorías, 5 usuarios con `sistema` al final), y se corrieron **119 comprobaciones, todas correctas**, con los mensajes reales de MySQL:

| Grupo | Qué se probó | Resultado |
| --- | --- | --- |
| A. Vidas completas | Camino feliz (101→103→104→105→104→106→107), rechazo dos veces y cancelación automática, reapertura y cancelación del Admin; versión, motivos, cambios de prioridad y descripción | ✅ los motivos de los dos rechazos se conservan; una sola fila activa; `docGeneral` y trackeo coinciden |
| B. Candados | 50 casos: roles, correos (incluso en MAYÚSCULAS), bloqueos, vacaciones, rangos de estatus, flujo 0, manager de otro flujo, folios duplicados, textos largos con acentos y emoji, prioridades, categorías | ✅ todos rechazados por el error correcto |
| C. Trackeo | Abrir antes de cerrar (`1062`), cerrar sin fecha, fecha con fila activa, fin antes del inicio, FKs, historial, **estatus de otro flujo (rechazado por las llaves compuestas)** | ✅ |
| D. Bloqueo optimista | Versión correcta cambia 1 fila; versión vieja cambia 0 (→ `409`) | ✅ |
| E. Comentarios, tokens, bitácora, cambios | Vacíos, motivos internos, hash corto, vigencia, Admin sobre sí mismo, valores iguales | ✅ |
| F. Vistas | Folio `TH-0001`, significado del estatus, `idBpmManager`, numeroUsuario del revisor y agente, `cumplio...`, `vencido` (folio cerrado nunca vence; abierto con límite pasado sí) | ✅ |
| G. Operación | Administradores activos, índice de bandejas usado (`EXPLAIN`) | ✅ |
| H. Concurrencia real | Dos conexiones a la vez sobre el mismo folio | ✅ una aplicó, la otra `1213 Deadlock`; el folio quedó coherente |
| I. `numeroUsuario` | Dos altas a la vez con valor temporal, luego `4000 + id` | ✅ |

**Lo que la corrida encontró y se corrigió:** (1) `numeroUsuario` era `VARCHAR(20)` pero el valor temporal con UUID mide 36 → se usa `UUID_SHORT()` (R5). (2) Mis primeras pruebas con acentos fallaron por la configuración de caracteres del cliente, **no** de la base; con `utf8mb4` pasan (descripción de 5000 caracteres con ñ y emoji). **Límites que la base no puede cubrir** (quedan como riesgos R13 a R15): bloquearse a sí mismo, `sistema` contado como administrador y el desfase `docGeneral`/trackeo, que **solo se detecta con una consulta** (incluida en la prueba automática que se programará).

## 12. Cómo migrar

Regla de Flyway: **una migración que ya se aplicó no se edita**. Hay dos caminos:

| | **A. Base limpia** (reescribir V1 y V2) | **B. Migración nueva (V3)** |
| --- | --- | --- |
| Qué se hace | Se reescribe `V1` con el esquema nuevo y `V2` con los datos semilla, y se **reinician** las bases | Se deja `V1` y `V2` y se escribe `V3` con `ALTER` y `RENAME` |
| Ventajas | Esquema limpio y legible; sin parches de renombrado | Respeta la regla al pie de la letra |
| Costo | Reiniciar la base local y la de Railway (los usuarios de prueba se recrean solos) | Una migración larga y delicada |
| Riesgo | Bajo: no hay datos reales y nadie más ha usado el back | Medio |

**Recomendación: A**, y **hacerlo una sola vez cuando estén diseñadas todas las tablas**, no por partes: cada reinicio obliga a ajustar el código y a rehacer las bases. Pasos: (1) reescribir V1 y V2; (2) local: `docker compose down -v` y `docker compose up -d`; (3) Railway: vaciar la base y volver a desplegar; (4) ajustar entidades, semilla, login y pruebas.

**Migración local hecha el 30 de noviembre** (opción A): `V1__init_schema.sql` (14 tablas y 4 vistas) y `V2__seed_catalogs.sql` (2 flujos, 8 estatus, 4 prioridades, 5 categorías) reemplazan a las anteriores; `ESQUEMA_BORRADOR.sql` ya cumplió su función y se **borró** (el esquema vive solo en V1). Se reinició la base local y la app arrancó: Flyway aplicó V1 y V2, **Hibernate validó** la entidad `User` contra `usuarios` y `DataSeeder` creó los 5 usuarios (`4001` a `4005`, con `sistema` al final y bloqueado). **Falta Railway** (vaciar la base y volver a desplegar).

## 13. Qué cambia en el código

**Hecho el 30 de noviembre en el back:** `User` y `DataSeeder` (campos en camelCase, `passHash`, `rol` en español, columnas del bloqueo, usuario `sistema`), `numeroUsuario` (temporal único con `NumeroUsuario` y luego 4000 + id), la estrategia de nombres de Hibernate, los enums `Role`, `TicketStatus` y `Priority`, `isEnabled() = !bloqueado`, el registro con nombres y apellidos separados y las pruebas (11 correctas; login, registro, `409` por correo repetido y `401` a un bloqueado con token vigente comprobados contra la base real). **Falta en el front** (`tickethub-web`): `register` manda `nombres`/`apellidoPaterno`/`apellidoMaterno` en lugar de `name`, y la respuesta trae `rol` (valores `SOLICITANTE`, `LIBERADOR`, `AGENTE`, `ADMINISTRADOR`) en lugar de `role`. **El bloqueo es la columna `bloqueado`** (como hoy `active`, pero **al revés**: `TRUE` = no puede entrar), así que hay que invertirla con cuidado.

## 14. Preguntas (todas resueltas el 29 de noviembre)

| # | Pregunta | Mi propuesta |
| --- | --- | --- |
| 7 | **Nombres de las vistas:** `vistaFolios` ahora, y `vistaFoliosSolicitudTicket` (folio + detalle) cuando esté definido el detalle | ✅ Sí: `vistaFolios` y `vistaFoliosSolicitudTicket` |
| 9 | ¿Un atajo para **vacaciones** (vista `usuariosEnVacaciones`)? | ✅ Sí: `usuariosEnVacaciones` (sección 4) |
| 10 | **Alcance del español:** ¿también el código Java y el JSON de la API? | ✅ Base de datos en español (negocio) con términos técnicos en inglés; el JSON de la API se decide al diseñar las pantallas |
| 11 | ¿Qué `numeroUsuario` lleva el usuario `sistema`? | ✅ El que le toque (se crea después del primer Admin, R6) |

## 15. Riesgos detectados y cómo se cubren (análisis del 29 de noviembre)

| # | Riesgo | Cómo se cubre | Estado |
| --- | --- | --- | --- |
| R1 | **Datos que se dicen dos veces y pueden desfasarse:** `docGeneral.idEstatus` ↔ fila activa del trackeo; `docTicketDetalle.idRevisor/idAgente` ↔ `idUsuarioAsignado` del trackeo; fechas límite ↔ pausas del trackeo | **Un solo método de servicio** escribe cambios de estatus y de responsable, **siempre en una transacción**. Prueba automática que recorre los folios y compara los pares. Nadie más escribe esas columnas | Mitigación definida |
| R2 | **Bloqueo optimista incompleto:** `version` vive en `docGeneral`; si dos personas cambian el **detalle** (agente, prioridad) a la vez, una pisa a la otra | **Toda escritura al detalle incrementa `docGeneral.version`** en la misma transacción | Mitigación definida |
| R3 | **Dos acciones al mismo tiempo sobre el mismo folio** | El índice único de la fila activa lo impide en la base; el código **traduce el error `1062` a `409`** (y reintenta si hay *deadlock*). **Comprobado en la corrida completa:** dos conexiones simultáneas sobre el mismo folio → una aplicó y la otra recibió `1213 Deadlock`, y el folio quedó **coherente** (una sola fila activa). Por eso el reintento es obligatorio | Mitigación definida |
| R4 | **Creación en dos pasos** (TIC-08): si falla el segundo, el folio queda en 101 sin revisor | La tarea diaria lo retoma; debe ser **idempotente** (no crear un segundo trackeo ni un segundo manager) | Mitigación definida |
| R5 | **`numeroUsuario` temporal:** si el valor temporal fuera el mismo para todos, **dos registros a la vez chocan** en el índice único | El valor temporal es **único**: `UUID_SHORT()` (cabe en `VARCHAR(20)`; un UUID normal mide 36 y **no** cabe, se descubrió en la corrida completa) y se reemplaza por `4000 + idUsuario` en la misma transacción | Mitigación definida |
| R6 | **Semilla de `sistema`:** el `CHECK` exige un administrador que lo bloquee, y ese administrador debe existir antes | Orden de la semilla: **primero el Admin, luego `sistema`** apuntando a él | Mitigación definida |
| R7 | **Solicitante bloqueado con folios abiertos** (102, 105, 106): REV-14 y AGE-08 protegen solo a Liberadores y agentes; en 105 el folio quedaría detenido sin plazo | Regla **BLO-08**: el Administrador cancela esos folios (`ADMIN_CANCEL`); el bloqueo no se impide, solo se avisa cuántos folios abiertos hay | ✅ decidido |
| R8 | **Vistas con `NOW(6)`:** hoy MySQL, la app y Hibernate están en UTC (verificado), pero un cambio de zona en el servidor movería los "vencidos" | Usar **`UTC_TIMESTAMP(6)`** en las vistas | Mitigación definida |
| R9 | **Boolean invertido:** hoy `active` = puede entrar; mañana `bloqueado` = no puede. El filtro JWT ya consulta al usuario en **cada** petición (verificado), así que un bloqueo corta el acceso al instante, pero `isEnabled()` debe pasar a `!bloqueado` | Prueba: usuario bloqueado con token válido recibe `401/403` | Mitigación definida |
| R10 | **Correos perdidos:** salen después del commit y en segundo plano, sin bandeja de salida; si fallan, no se reintentan | Registrar el fallo en el log; la tabla de correos (opcional) solo si sobra tiempo | aceptado para el mínimo |
| R11 | **Estatus y prioridades escritos en tabla y en enum de Java** | Prueba automática que compara enum y tabla | Mitigación definida |
| R12 | **El trackeo aceptaba un estatus de otro flujo.** ✅ **Blindado (decisión de Diego, 29 nov):** `bpmInstanceTracker` lleva `idFlujo` con dos llaves compuestas, `(idBpmManager, idFlujo)` → `bpmManager` y `(idEstatus, idFlujo)` → `estatus` (que ahora tiene `UNIQUE (idEstatus, idFlujo)`). Un paso con un estatus que no es del flujo del folio se rechaza con `1452`. **Costo:** los estatus compartidos (flujo 0, ids 0 a 99, hoy vacíos) no podrían usarse en el trackeo; si algún día hacen falta, se revisa | Probado (C9, C9b, C9c) | ✅ |
| R13 | **Nadie impide en la base que un usuario se bloquee a sí mismo** (ROL-03): MySQL no permite `CHECK` sobre la columna autoincremental. La bitácora sí lo impide | El servicio lo rechaza y hay una prueba | Mitigación definida |
| R14 | **`sistema` tiene rol `ADMINISTRADOR`** (bloqueado): un `COUNT` de administradores sin filtrar da 2 donde hay 1 (ROL-04) | Toda consulta de "administradores activos" lleva `bloqueado = 0` | Mitigación definida |
| R15 | **Unicidad sin acentos ni mayúsculas:** la base distingue **nada** entre `Otro`, `otro` y `ótro` (categorías, correos). Es lo deseado, pero el mensaje de error debe decir "ya existe" | Traducir `1062` a `409` con mensaje claro | Mitigación definida |

