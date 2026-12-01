-- V2: catálogos iniciales (flujos, estatus, prioridades y categorías).
-- Los usuarios semilla los crea DataSeeder al arrancar.

INSERT INTO flujos (idFlujo, clave, nombre, descripcion, creadoEn, actualizadoEn) VALUES
    (0, 'todos', 'Todos los flujos', 'Etiqueta: lo que aplica a cualquier flujo. No se usa en folios', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
    (1, 'solicitudTicket', 'Solicitud de folio', 'Folios de ayuda y soporte', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));

INSERT INTO estatus (idEstatus, idFlujo, nombre, descripcion, etiquetaSolicitante, esFinal, relojSla) VALUES
    (101, 1, 'Folio en revisión', 'El folio ya se creó (tiene número y SLA) y está por llegar a la bandeja de un Liberador. Dura un instante, salvo que no haya Liberador disponible', 'Enviado', FALSE, 'CORRE'),
    (102, 1, 'Folio rechazado', 'El Liberador rechazó el folio y pidió una corrección. El solicitante debe corregirlo dentro del plazo del flujo; el SLA está en pausa', 'Necesita tu corrección', FALSE, 'PAUSADO'),
    (103, 1, 'En liberación', 'El folio está en la bandeja de un Liberador, que lo revisa para rechazarlo, cancelarlo o liberarlo y asignarle un agente', 'En revisión', FALSE, 'CORRE'),
    (104, 1, 'En proceso', 'Un agente tiene asignado el folio y trabaja en él. El SLA corre', 'En atención', FALSE, 'CORRE'),
    (105, 1, 'En espera de información', 'El agente pidió datos al solicitante y espera su respuesta. El SLA está en pausa', 'Esperando tu respuesta', FALSE, 'PAUSADO'),
    (106, 1, 'Resuelto', 'El agente dio la solución. El solicitante puede confirmarla o reabrir el folio dentro del plazo; si no responde, se cierra solo', 'Resuelto, confírmalo', FALSE, 'DETENIDO'),
    (107, 1, 'Cerrado', 'El folio terminó: el solicitante confirmó la solución o venció el plazo sin respuesta. Ya no admite cambios', 'Cerrado', TRUE, 'DETENIDO'),
    (108, 1, 'Cancelado', 'El folio terminó sin resolverse: lo canceló el Liberador o el Administrador, o venció el plazo para corregirlo. Ya no admite cambios', 'Cancelado', TRUE, 'DETENIDO');

INSERT INTO prioridades (idPrioridad, clave, nombre, horasRespuesta, horasResolucion) VALUES
    (1, 'CRITICA', 'Crítica', 1, 4),
    (2, 'ALTA', 'Alta', 4, 24),
    (3, 'MEDIA', 'Media', 8, 72),
    (4, 'BAJA', 'Baja', 24, 120);

INSERT INTO categorias (nombre, descripcion) VALUES
    ('Hardware', 'Equipos, impresoras, periféricos'),
    ('Software', 'Instalación o fallas de programas'),
    ('Red', 'Internet, WiFi, VPN'),
    ('Accesos', 'Cuentas, contraseñas y permisos'),
    ('Otro', 'Lo que no encaja en las demás');
