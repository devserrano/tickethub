# Reglas de negocio

## Cuentas y autenticación (AUT)

| ID | Regla |
| --- | --- |
| AUT-01 | El registro es abierto y toda cuenta nueva es de Solicitante |
| AUT-02 | El correo es único y se guarda en minúsculas y sin espacios |
| AUT-03 | La contraseña tiene de 8 a 72 caracteres y se guarda con BCrypt; la aplicación web pide además una mayúscula y un número |
| AUT-04 | El inicio de sesión entrega un token JWT válido por 60 minutos |
| AUT-05 | Correo inexistente, contraseña incorrecta y cuenta bloqueada dan el mismo mensaje |
| AUT-06 | Un usuario bloqueado pierde el acceso al instante |
| AUT-07 | Un token vencido o alterado responde `401` |
| AUT-08 | El enlace de recuperación es de un solo uso, vence a los 30 minutos y solo se guarda su hash |
| AUT-09 | Cambiar la contraseña desde el perfil exige la actual |
| AUT-10 | Cerrar sesión borra el token del navegador |
| AUT-13 | El número de usuario lo genera el sistema a partir de 4001 |

## Roles y permisos (ROL)

| ID | Regla |
| --- | --- |
| ROL-01 | Hay cuatro roles: Solicitante, Liberador, Agente y Administrador |
| ROL-05 | Todos los roles pueden crear folios |
| ROL-06 | El Solicitante ve los folios que creó |
| ROL-07 | El Liberador ve los que creó y los que le tocó revisar |
| ROL-08 | El Agente ve los que creó y los que tiene asignados |
| ROL-09 | El Administrador ve todos los folios y descarga el reporte |
| ROL-10 | Un folio que no se puede ver responde `404` |
| ROL-14 | Nadie revisa ni atiende su propio folio; el Administrador sí puede revisarlo |
| BLO-07 | El usuario `sistema` está siempre bloqueado y firma las asignaciones automáticas |

## Folios (TIC)

| ID | Regla |
| --- | --- |
| TIC-01 | Título de 1 a 120 caracteres, descripción de 1 a 5000 y una categoría activa |
| TIC-02 | El número de folio (`TH-0001`) es único y no cambia |
| TIC-03 | Un folio enviado solo se corrige cuando está rechazado, y solo por quien lo creó |
| TIC-06 | Los folios no se borran: se cancelan |
| TIC-09 | Hasta 5 adjuntos por folio (JPG, PNG o PDF de máximo 5 MB); el tipo se valida por su contenido; no se aceptan en folios cerrados o cancelados |

## Revisión y atención (REV)

| ID | Regla |
| --- | --- |
| REV-01 | El folio va al Liberador disponible con menos folios en su bandeja; en empate, al que lleva más tiempo sin recibir uno |
| REV-02 | El reparto bloquea el conteo para que dos folios simultáneos no caigan al mismo Liberador |
| REV-03 | Si no hay Liberador disponible, el folio se queda en 101 |
| REV-04 | Solo el Liberador del folio o el Administrador deciden sobre él |
| REV-05 | El Liberador puede liberar (con agente), rechazar o cancelar |
| REV-06 | Rechazar y cancelar exigen un motivo de 1 a 500 caracteres |
| REV-09 | Un folio corregido regresa al mismo Liberador si sigue disponible |
| AGE-01 | El agente debe estar disponible y no ser quien creó el folio |
| AGE-05 | Solo el agente asignado o el Administrador resuelven |
| AGE-07 | La solución es obligatoria (1 a 2000 caracteres) |
| CIE-01 | Solo quien creó el folio confirma la solución |

## SLA y prioridad

| ID | Regla |
| --- | --- |
| GEM-02 | Todo folio nace con prioridad Media |
| SLA-01 | Respuesta y resolución por prioridad: Crítica 1 y 4 h, Alta 4 y 24 h, Media 8 y 72 h, Baja 24 y 120 h |
| SLA-02 | Las horas son naturales |
| SLA-04 | La respuesta se cumple al liberar y la resolución al resolver |
| SLA-05 | El tiempo en estatus rechazado no cuenta: las fechas límite se recorren al reenviar |
| SLA-09 | Los folios vencidos se calculan al consultar |

## Correos (COR)

| ID | Regla |
| --- | --- |
| COR-01 | Se envían después de guardar y en segundo plano; si fallan, la acción se conserva |
| COR-04 | El solicitante recibe aviso cuando su folio se crea, asigna, rechaza, cancela o resuelve |
| COR-05 | El Liberador recibe aviso de los folios nuevos y corregidos |
| COR-06 | El agente recibe aviso de los folios que se le asignan |

## Historial, seguridad y datos

| ID | Regla |
| --- | --- |
| HIS-01 | El historial solo se agrega |
| HIS-02 | Cada paso guarda quién, qué acción y cuándo |
| HIS-03 | Las acciones automáticas las firma el usuario `sistema` |
| TRK-03 | Cada folio tiene un solo paso activo |
| SEG-01 | Las fechas se guardan en UTC |
| SEG-02 | El texto de los usuarios se muestra como texto, nunca como HTML |
| SEG-03 | Los secretos viven en variables de entorno |
| SEG-04 | CORS solo permite los orígenes configurados |
| SEG-06 | Los errores se devuelven con el mismo formato (`ProblemDetail`) |
| SEG-07 | La aplicación usa un usuario de base de datos limitado a su propia base |
| AUTO-01 | Si dos personas cambian el mismo folio, gana la primera y la segunda recibe `409` |
| CAT-01 | Las categorías no se borran: se desactivan |
| CAT-04 | Categorías iniciales: Hardware, Software, Red, Accesos y Otro |
