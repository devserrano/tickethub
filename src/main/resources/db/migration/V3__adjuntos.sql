-- V3: archivos adjuntos de un folio (imagen JPG o PNG, o PDF), guardados en la base de datos.
-- Se guardan aquí y no en disco porque Railway no conserva archivos entre despliegues. Solo se agregan:
-- un adjunto no se edita ni se borra. El límite de tamaño (5 MB) y de cantidad (5 por folio) los valida el servicio;
-- la base protege lo que sí puede: tipo permitido, tamaño coherente y que el folio y quien lo subió existan.

CREATE TABLE adjuntos (
    idAdjunto BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    idFolio BIGINT NOT NULL,
    idUsuario BIGINT NOT NULL,
    nombreOriginal VARCHAR(150) NOT NULL,
    tipo VARCHAR(30) NOT NULL,
    tamano INT NOT NULL,
    contenido MEDIUMBLOB NOT NULL,
    creadoEn DATETIME(6) NOT NULL,
    CONSTRAINT fkAdjuntosFolio FOREIGN KEY (idFolio) REFERENCES docGeneral (idFolio),
    CONSTRAINT fkAdjuntosUsuario FOREIGN KEY (idUsuario) REFERENCES usuarios (idUsuario),
    CONSTRAINT ckAdjuntosTipo CHECK (tipo IN ('image/jpeg', 'image/png', 'application/pdf')),
    CONSTRAINT ckAdjuntosTamano CHECK (tamano BETWEEN 1 AND 5242880),
    CONSTRAINT ckAdjuntosNombre CHECK (CHAR_LENGTH(TRIM(nombreOriginal)) >= 1),
    INDEX ixAdjuntosFolio (idFolio, creadoEn)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
