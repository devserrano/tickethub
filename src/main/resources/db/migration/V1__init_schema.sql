-- V1: esquema de TicketHub (MySQL 8.4). Reescrito desde cero el 29 de noviembre de 2026 con el diseño
-- aprobado de docs/datos/BASE_DE_DATOS.md (nombres en camelCase, ver sus convenciones).
-- Fechas: DATETIME(6) guardadas en UTC (el servidor y Hibernate usan UTC).
-- Regla de oro: una vez que el equipo aplicó esta migración NO se edita; los cambios van en V3, V4...
-- Los usuarios (incluido `sistema`) los crea DataSeeder al arrancar, porque sus contraseñas vienen del .env.

CREATE TABLE flujos (
  idFlujo SMALLINT NOT NULL PRIMARY KEY,
  clave VARCHAR(30) NOT NULL,
  nombre VARCHAR(60) NOT NULL,
  descripcion VARCHAR(255) NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  usaGemini BOOLEAN NOT NULL DEFAULT TRUE,
  permiteReapertura BOOLEAN NOT NULL DEFAULT TRUE,
  cierreAutomatico BOOLEAN NOT NULL DEFAULT TRUE,
  cancelacionAutomatica BOOLEAN NOT NULL DEFAULT TRUE,
  geminiSegundosMax TINYINT UNSIGNED NOT NULL DEFAULT 4,
  diasParaCorregir TINYINT UNSIGNED NOT NULL DEFAULT 7,
  diasParaConfirmar TINYINT UNSIGNED NOT NULL DEFAULT 3,
  diasParaReabrir TINYINT UNSIGNED NOT NULL DEFAULT 3,
  reaperturasMaximas TINYINT UNSIGNED NOT NULL DEFAULT 3,
  creadoEn DATETIME(6) NOT NULL,
  actualizadoEn DATETIME(6) NOT NULL,
  CONSTRAINT uqFlujosClave UNIQUE (clave)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE estatus (
  idEstatus SMALLINT NOT NULL PRIMARY KEY,
  idFlujo SMALLINT NOT NULL,
  nombre VARCHAR(40) NOT NULL,
  descripcion VARCHAR(255) NOT NULL,
  etiquetaSolicitante VARCHAR(40) NOT NULL,
  esFinal BOOLEAN NOT NULL DEFAULT FALSE,
  relojSla VARCHAR(10) NOT NULL,
  CONSTRAINT fkEstatusFlujo FOREIGN KEY (idFlujo) REFERENCES flujos(idFlujo),
  CONSTRAINT ckEstatusReloj CHECK (relojSla IN ('CORRE','PAUSADO','DETENIDO')),
  CONSTRAINT ckEstatusRango CHECK (idEstatus DIV 100 = idFlujo),
  CONSTRAINT uqEstatusFlujo UNIQUE (idEstatus, idFlujo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE usuarios (
  idUsuario BIGINT AUTO_INCREMENT PRIMARY KEY,
  numeroUsuario VARCHAR(20) NOT NULL,
  nombres VARCHAR(80) NOT NULL,
  apellidoPaterno VARCHAR(50) NOT NULL,
  apellidoMaterno VARCHAR(50) NULL,
  email VARCHAR(150) NOT NULL,
  telefono VARCHAR(20) NULL,
  passHash VARCHAR(255) NOT NULL,
  rol VARCHAR(20) NOT NULL,
  bloqueado BOOLEAN NOT NULL DEFAULT FALSE,
  tipoBloqueo VARCHAR(10) NULL,
  motivoBloqueo VARCHAR(500) NULL,
  bloqueadoEn DATETIME(6) NULL,
  idAdministradorBloqueo BIGINT NULL,
  creadoEn DATETIME(6) NOT NULL,
  actualizadoEn DATETIME(6) NOT NULL,
  CONSTRAINT uqUsuariosNumero UNIQUE (numeroUsuario),
  CONSTRAINT uqUsuariosEmail UNIQUE (email),
  CONSTRAINT fkUsuariosAdministradorBloqueo FOREIGN KEY (idAdministradorBloqueo) REFERENCES usuarios(idUsuario),
  CONSTRAINT ckUsuariosRol CHECK (rol IN ('SOLICITANTE','LIBERADOR','AGENTE','ADMINISTRADOR')),
  CONSTRAINT ckUsuariosTipoBloqueo CHECK (tipoBloqueo IS NULL OR tipoBloqueo IN ('BLOQUEO','BAJA')),
  CONSTRAINT ckUsuariosBloqueoCoherente CHECK (
    (bloqueado = 0 AND tipoBloqueo IS NULL AND motivoBloqueo IS NULL AND bloqueadoEn IS NULL AND idAdministradorBloqueo IS NULL)
 OR (bloqueado = 1 AND tipoBloqueo IS NOT NULL AND motivoBloqueo IS NOT NULL AND bloqueadoEn IS NOT NULL AND idAdministradorBloqueo IS NOT NULL)),
  INDEX ixUsuariosRolBloqueado (rol, bloqueado)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE vacaciones (
  idVacacion BIGINT AUTO_INCREMENT PRIMARY KEY,
  idUsuario BIGINT NOT NULL,
  activa BOOLEAN NOT NULL DEFAULT TRUE,
  iniciaEn DATETIME(6) NOT NULL,
  terminaEn DATETIME(6) NULL,
  idAdministrador BIGINT NOT NULL,
  creadoEn DATETIME(6) NOT NULL,
  activaUnica TINYINT GENERATED ALWAYS AS (IF(activa, 1, NULL)) STORED,
  CONSTRAINT fkVacacionesUsuario FOREIGN KEY (idUsuario) REFERENCES usuarios(idUsuario),
  CONSTRAINT fkVacacionesAdministrador FOREIGN KEY (idAdministrador) REFERENCES usuarios(idUsuario),
  CONSTRAINT uqVacacionesUnaActiva UNIQUE (idUsuario, activaUnica)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE bpmManager (
  idBpmManager BIGINT AUTO_INCREMENT PRIMARY KEY,
  idFlujo SMALLINT NOT NULL,
  creadoEn DATETIME(6) NOT NULL,
  CONSTRAINT fkBpmManagerFlujo FOREIGN KEY (idFlujo) REFERENCES flujos(idFlujo),
  CONSTRAINT ckBpmManagerFlujoReal CHECK (idFlujo > 0),
  CONSTRAINT uqBpmManagerFlujo UNIQUE (idBpmManager, idFlujo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE docGeneral (
  idFolio BIGINT AUTO_INCREMENT PRIMARY KEY,
  idFlujo SMALLINT NOT NULL,
  idEstatus SMALLINT NOT NULL,
  titulo VARCHAR(120) NOT NULL,
  idCreador BIGINT NOT NULL,
  version BIGINT NOT NULL DEFAULT 0,
  idBpmManager BIGINT NOT NULL,
  creadoEn DATETIME(6) NOT NULL,
  actualizadoEn DATETIME(6) NOT NULL,
  CONSTRAINT uqDocGeneralManager UNIQUE (idBpmManager),
  CONSTRAINT fkDocGeneralFlujo FOREIGN KEY (idFlujo) REFERENCES flujos(idFlujo),
  CONSTRAINT fkDocGeneralEstatus FOREIGN KEY (idEstatus) REFERENCES estatus(idEstatus),
  CONSTRAINT fkDocGeneralCreador FOREIGN KEY (idCreador) REFERENCES usuarios(idUsuario),
  CONSTRAINT fkDocGeneralManager FOREIGN KEY (idBpmManager, idFlujo) REFERENCES bpmManager(idBpmManager, idFlujo),
  CONSTRAINT ckDocGeneralFlujoReal CHECK (idFlujo > 0),
  CONSTRAINT ckDocGeneralEstatusDelFlujo CHECK (idEstatus DIV 100 = idFlujo OR idEstatus < 100),
  INDEX ixDocGeneralFlujoEstatus (idFlujo, idEstatus),
  INDEX ixDocGeneralCreador (idCreador)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE bpmInstanceTracker (
  idTracker BIGINT AUTO_INCREMENT PRIMARY KEY,
  idBpmManager BIGINT NOT NULL,
  idFlujo SMALLINT NOT NULL,
  idEstatus SMALLINT NOT NULL,
  idUsuarioAsignado BIGINT NULL,
  idUsuarioActor BIGINT NOT NULL,
  accionEntrada VARCHAR(30) NOT NULL,
  activo BOOLEAN NOT NULL,
  iniciaEn DATETIME(6) NOT NULL,
  terminaEn DATETIME(6) NULL,
  activoUnico TINYINT GENERATED ALWAYS AS (IF(activo, 1, NULL)) STORED,
  CONSTRAINT fkTrackerManager FOREIGN KEY (idBpmManager, idFlujo) REFERENCES bpmManager(idBpmManager, idFlujo),
  CONSTRAINT fkTrackerEstatus FOREIGN KEY (idEstatus, idFlujo) REFERENCES estatus(idEstatus, idFlujo),
  CONSTRAINT fkTrackerAsignado FOREIGN KEY (idUsuarioAsignado) REFERENCES usuarios(idUsuario),
  CONSTRAINT fkTrackerActor FOREIGN KEY (idUsuarioActor) REFERENCES usuarios(idUsuario),
  CONSTRAINT uqTrackerUnaActiva UNIQUE (idBpmManager, activoUnico),
  CONSTRAINT ckTrackerActivoCoherente CHECK ((activo = 1 AND terminaEn IS NULL) OR (activo = 0 AND terminaEn IS NOT NULL)),
  CONSTRAINT ckTrackerFechas CHECK (terminaEn IS NULL OR terminaEn >= iniciaEn),
  INDEX ixTrackerHistorial (idBpmManager, iniciaEn),
  INDEX ixTrackerBandejas (activo, idEstatus, idUsuarioAsignado)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE categorias (
  idCategoria SMALLINT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(60) NOT NULL,
  descripcion VARCHAR(255) NULL,
  activa BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT uqCategoriasNombre UNIQUE (nombre)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE prioridades (
  idPrioridad SMALLINT NOT NULL PRIMARY KEY,
  clave VARCHAR(10) NOT NULL,
  nombre VARCHAR(30) NOT NULL,
  horasRespuesta SMALLINT UNSIGNED NOT NULL,
  horasResolucion SMALLINT UNSIGNED NOT NULL,
  CONSTRAINT uqPrioridadesClave UNIQUE (clave),
  CONSTRAINT ckPrioridadesClave CHECK (clave IN ('CRITICA','ALTA','MEDIA','BAJA')),
  CONSTRAINT ckPrioridadesHoras CHECK (horasResolucion >= horasRespuesta)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE docTicketDetalle (
  idFolio BIGINT NOT NULL PRIMARY KEY,
  descripcion VARCHAR(5000) NOT NULL,
  idCategoria SMALLINT NOT NULL,
  idPrioridad SMALLINT NULL,
  origenPrioridad VARCHAR(10) NULL,
  idRevisor BIGINT NULL,
  idAgente BIGINT NULL,
  solucion VARCHAR(2000) NULL,
  motivoRechazo VARCHAR(500) NULL,
  motivoCancelacion VARCHAR(500) NULL,
  reaperturas TINYINT UNSIGNED NOT NULL DEFAULT 0,
  limiteRespuestaEn DATETIME(6) NULL,
  limiteResolucionEn DATETIME(6) NULL,
  primeraRespuestaEn DATETIME(6) NULL,
  resueltoEn DATETIME(6) NULL,
  CONSTRAINT fkDetalleFolio FOREIGN KEY (idFolio) REFERENCES docGeneral(idFolio),
  CONSTRAINT fkDetalleCategoria FOREIGN KEY (idCategoria) REFERENCES categorias(idCategoria),
  CONSTRAINT fkDetallePrioridad FOREIGN KEY (idPrioridad) REFERENCES prioridades(idPrioridad),
  CONSTRAINT fkDetalleRevisor FOREIGN KEY (idRevisor) REFERENCES usuarios(idUsuario),
  CONSTRAINT fkDetalleAgente FOREIGN KEY (idAgente) REFERENCES usuarios(idUsuario),
  CONSTRAINT ckDetalleOrigen CHECK (origenPrioridad IS NULL OR origenPrioridad IN ('GEMINI','OMISION','LIBERADOR')),
  CONSTRAINT ckDetallePrioridadOrigen CHECK ((idPrioridad IS NULL AND origenPrioridad IS NULL) OR (idPrioridad IS NOT NULL AND origenPrioridad IS NOT NULL)),
  CONSTRAINT ckDetalleLimites CHECK (limiteRespuestaEn IS NULL OR limiteResolucionEn IS NULL OR limiteResolucionEn >= limiteRespuestaEn),
  INDEX ixDetalleAgente (idAgente),
  INDEX ixDetalleRevisor (idRevisor),
  INDEX ixDetalleLimiteResolucion (limiteResolucionEn)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE comentarios (
  idComentario BIGINT AUTO_INCREMENT PRIMARY KEY,
  idFolio BIGINT NOT NULL,
  idAutor BIGINT NOT NULL,
  texto VARCHAR(2000) NOT NULL,
  interno BOOLEAN NOT NULL DEFAULT FALSE,
  accion VARCHAR(30) NULL,
  creadoEn DATETIME(6) NOT NULL,
  CONSTRAINT fkComentariosFolio FOREIGN KEY (idFolio) REFERENCES docGeneral(idFolio),
  CONSTRAINT fkComentariosAutor FOREIGN KEY (idAutor) REFERENCES usuarios(idUsuario),
  CONSTRAINT ckComentariosTexto CHECK (CHAR_LENGTH(TRIM(texto)) >= 1),
  CONSTRAINT ckComentariosAccion CHECK (accion IS NULL OR accion IN ('REJECT','CANCEL','REOPEN','REQUEST_INFO','RESPOND','RESOLVE')),
  CONSTRAINT ckComentariosAccionVisible CHECK (accion IS NULL OR interno = 0),
  INDEX ixComentariosFolio (idFolio, creadoEn)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE tokensRecuperacion (
  idToken BIGINT AUTO_INCREMENT PRIMARY KEY,
  idUsuario BIGINT NOT NULL,
  tokenHash CHAR(64) NOT NULL,
  creadoEn DATETIME(6) NOT NULL,
  venceEn DATETIME(6) NOT NULL,
  usadoEn DATETIME(6) NULL,
  CONSTRAINT fkTokensRecuperacionUsuario FOREIGN KEY (idUsuario) REFERENCES usuarios(idUsuario),
  CONSTRAINT uqTokensRecuperacionHash UNIQUE (tokenHash),
  CONSTRAINT ckTokensRecuperacionHash CHECK (CHAR_LENGTH(tokenHash) = 64),
  CONSTRAINT ckTokensRecuperacionVence CHECK (venceEn > creadoEn),
  CONSTRAINT ckTokensRecuperacionUso CHECK (usadoEn IS NULL OR usadoEn >= creadoEn),
  INDEX ixTokensRecuperacionUsuario (idUsuario, creadoEn)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE bitacoraAdministrativa (
  idBitacora BIGINT AUTO_INCREMENT PRIMARY KEY,
  idAdministrador BIGINT NOT NULL,
  idUsuarioAfectado BIGINT NOT NULL,
  accion VARCHAR(15) NOT NULL,
  rolAnterior VARCHAR(20) NULL,
  rolNuevo VARCHAR(20) NULL,
  motivo VARCHAR(500) NULL,
  creadoEn DATETIME(6) NOT NULL,
  CONSTRAINT fkBitacoraAdministrador FOREIGN KEY (idAdministrador) REFERENCES usuarios(idUsuario),
  CONSTRAINT fkBitacoraAfectado FOREIGN KEY (idUsuarioAfectado) REFERENCES usuarios(idUsuario),
  CONSTRAINT ckBitacoraAccion CHECK (accion IN ('BLOQUEO','BAJA','DESBLOQUEO','CAMBIO_ROL')),
  CONSTRAINT ckBitacoraRolAnterior CHECK (rolAnterior IS NULL OR rolAnterior IN ('SOLICITANTE','LIBERADOR','AGENTE','ADMINISTRADOR')),
  CONSTRAINT ckBitacoraRolNuevo CHECK (rolNuevo IS NULL OR rolNuevo IN ('SOLICITANTE','LIBERADOR','AGENTE','ADMINISTRADOR')),
  CONSTRAINT ckBitacoraCoherente CHECK (
    (accion IN ('BLOQUEO','BAJA') AND motivo IS NOT NULL AND CHAR_LENGTH(TRIM(motivo)) >= 1 AND rolAnterior IS NULL AND rolNuevo IS NULL)
 OR (accion = 'DESBLOQUEO' AND rolAnterior IS NULL AND rolNuevo IS NULL)
 OR (accion = 'CAMBIO_ROL' AND rolAnterior IS NOT NULL AND rolNuevo IS NOT NULL AND rolAnterior <> rolNuevo)),
  CONSTRAINT ckBitacoraNoSiMismo CHECK (idAdministrador <> idUsuarioAfectado),
  INDEX ixBitacoraAfectado (idUsuarioAfectado, creadoEn),
  INDEX ixBitacoraAdministrador (idAdministrador, creadoEn)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
CREATE TABLE folioCambios (
  idCambio BIGINT AUTO_INCREMENT PRIMARY KEY,
  idFolio BIGINT NOT NULL,
  idUsuario BIGINT NOT NULL,
  campo VARCHAR(30) NOT NULL,
  valorAnterior VARCHAR(5000) NULL,
  valorNuevo VARCHAR(5000) NULL,
  creadoEn DATETIME(6) NOT NULL,
  CONSTRAINT fkFolioCambiosFolio FOREIGN KEY (idFolio) REFERENCES docGeneral(idFolio),
  CONSTRAINT fkFolioCambiosUsuario FOREIGN KEY (idUsuario) REFERENCES usuarios(idUsuario),
  CONSTRAINT ckFolioCambiosCampo CHECK (campo IN ('titulo','descripcion','idCategoria','idPrioridad')),
  CONSTRAINT ckFolioCambiosDistinto CHECK (NOT (valorAnterior <=> valorNuevo)),
  INDEX ixFolioCambiosFolio (idFolio, creadoEn)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE VIEW usuariosBloqueados AS
SELECT u.idUsuario, u.numeroUsuario, u.email, u.rol, u.nombres, u.apellidoPaterno, u.apellidoMaterno,
       u.tipoBloqueo AS tipo, u.motivoBloqueo AS motivo, u.bloqueadoEn,
       a.idUsuario AS idAdministrador, a.numeroUsuario AS numeroAdministrador
FROM usuarios u LEFT JOIN usuarios a ON a.idUsuario = u.idAdministradorBloqueo
WHERE u.bloqueado = 1;

CREATE VIEW usuariosEnVacaciones AS
SELECT u.idUsuario, u.numeroUsuario, u.nombres, u.apellidoPaterno, u.apellidoMaterno, u.rol,
       v.iniciaEn, v.idAdministrador
FROM vacaciones v JOIN usuarios u ON u.idUsuario = v.idUsuario
WHERE v.activa = 1;

CREATE VIEW vistaFolios AS
SELECT d.idFolio, CONCAT('TH-', LPAD(d.idFolio, 4, '0')) AS folio, d.idBpmManager,
       f.nombre AS flujo, e.nombre AS estatus, e.descripcion AS significadoEstatus,
       e.etiquetaSolicitante, d.titulo,
       c.numeroUsuario AS numeroCreador, c.nombres AS creadorNombres,
       c.apellidoPaterno AS creadorApellidoPaterno, c.apellidoMaterno AS creadorApellidoMaterno,
       d.creadoEn, d.actualizadoEn
FROM docGeneral d
JOIN flujos f ON f.idFlujo = d.idFlujo
JOIN estatus e ON e.idEstatus = d.idEstatus
JOIN usuarios c ON c.idUsuario = d.idCreador;

CREATE VIEW vistaFoliosSolicitudTicket AS
SELECT v.*, t.descripcion, cat.nombre AS categoria, p.clave AS prioridad, t.origenPrioridad,
       rv.numeroUsuario AS numeroRevisor, ag.numeroUsuario AS numeroAgente,
       t.solucion, t.motivoRechazo, t.motivoCancelacion, t.reaperturas,
       t.limiteRespuestaEn, t.limiteResolucionEn, t.primeraRespuestaEn, t.resueltoEn,
       CASE WHEN t.limiteRespuestaEn IS NULL OR t.primeraRespuestaEn IS NULL THEN NULL
            ELSE t.primeraRespuestaEn <= t.limiteRespuestaEn END AS cumplioRespuesta,
       CASE WHEN t.limiteResolucionEn IS NULL OR t.resueltoEn IS NULL THEN NULL
            ELSE t.resueltoEn <= t.limiteResolucionEn END AS cumplioResolucion,
       CASE WHEN e.esFinal = 1 OR t.limiteResolucionEn IS NULL THEN 0
            ELSE UTC_TIMESTAMP(6) > t.limiteResolucionEn END AS vencido
FROM vistaFolios v
JOIN docGeneral d ON d.idFolio = v.idFolio
JOIN estatus e ON e.idEstatus = d.idEstatus
JOIN docTicketDetalle t ON t.idFolio = v.idFolio
JOIN categorias cat ON cat.idCategoria = t.idCategoria
LEFT JOIN prioridades p ON p.idPrioridad = t.idPrioridad
LEFT JOIN usuarios rv ON rv.idUsuario = t.idRevisor
LEFT JOIN usuarios ag ON ag.idUsuario = t.idAgente;
