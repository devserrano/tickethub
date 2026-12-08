# Base de datos

MySQL 8.4, con el esquema versionado por Flyway en `src/main/resources/db/migration`:

| Migración | Contenido |
| --- | --- |
| `V1__init_schema.sql` | 14 tablas y 4 vistas |
| `V2__seed_catalogs.sql` | Flujos, estatus, prioridades y categorías |
| `V3__adjuntos.sql` | Archivos adjuntos |

El modelo entidad-relación está en [`../diagramas/er-tickethub.png`](../diagramas/er-tickethub.png).

## Convenciones

- Nombres en español y `camelCase`; los términos técnicos en inglés (`passHash`, `version`, `tokenHash`).
- Llaves primarias `id` + entidad (`idUsuario`); fechas de registro con sufijo `En`.
- Fechas `DATETIME(6)` en UTC.
- Restricciones con prefijo: `uq`, `fk`, `ck`, `ix`.

## Tablas

| Tabla | Guarda |
| --- | --- |
| `usuarios` | Cuentas, rol y datos de bloqueo |
| `tokensRecuperacion` | Enlaces para restablecer la contraseña (solo el hash) |
| `flujos` | Catálogo de flujos y sus parámetros |
| `estatus` | Estatus de cada flujo, etiqueta para el solicitante y reloj de SLA |
| `docGeneral` | Datos principales de cada folio |
| `docTicketDetalle` | Descripción, categoría, prioridad, responsables, solución y fechas de SLA |
| `bpmManager` | Instancia de flujo de cada folio |
| `bpmInstanceTracker` | Historial: un registro por paso, con uno solo activo |
| `categorias` | Categorías de los folios |
| `prioridades` | Prioridades y sus horas de SLA |
| `adjuntos` | Archivos de cada folio |
| `comentarios`, `folioCambios`, `vacaciones`, `bitacoraAdministrativa` | Reservadas para la siguiente versión |

## Vistas

| Vista | Muestra |
| --- | --- |
| `vistaFolios` | Folio con flujo, estatus y creador |
| `vistaFoliosSolicitudTicket` | Folio completo con categoría, prioridad, responsables y cumplimiento de SLA |
| `usuariosBloqueados` | Usuarios bloqueados |
| `usuariosEnVacaciones` | Usuarios en vacaciones |

## Reglas que garantiza la base

- Correo y número de usuario únicos; rol dentro de los cuatro permitidos.
- Un folio no puede tener un estatus de otro flujo.
- Un solo paso activo por folio.
- Adjuntos solo JPG, PNG o PDF de hasta 5 MB.
- Control de concurrencia con la columna `docGeneral.version`.

## Consultas útiles

```sql
SELECT folio, titulo, estatus, prioridad, vencido FROM vistaFoliosSolicitudTicket ORDER BY idFolio DESC LIMIT 10;
SELECT estatus, COUNT(*) AS total FROM vistaFolios GROUP BY estatus;
SELECT numeroUsuario, email, rol FROM usuarios ORDER BY idUsuario;
```

## Cambios al esquema

Una migración aplicada no se edita. Todo cambio se agrega en un archivo nuevo (`V4__descripcion.sql`).
