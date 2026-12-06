# Contrato de la API (parcial)

**Estado:** solo lo que ya está **construido y probado**, más lo que sigue de autenticación. Los folios, la administración de usuarios, las categorías y las métricas se documentan **al congelar** el flujo y la base de datos, porque los nombres de los campos dependen del esquema en español.

- Local: `http://localhost:8080` · Railway: `https://tickethub-production-b2841789.up.railway.app`
- Todo es JSON. Las rutas protegidas piden `Authorization: Bearer <token>`.

## Convenciones

Errores, siempre en este formato (`errors` solo en `400`):

```json
{ "title": "Datos inválidos", "status": 400, "detail": "Revisa los campos marcados.",
  "errors": { "email": "El correo no tiene un formato válido" } }
```

| Código | Cuándo |
| --- | --- |
| 400 | Datos inválidos |
| 401 | Sin token, token inválido o vencido, o credenciales incorrectas |
| 403 | Su rol no puede hacer eso |
| 404 | No existe, **o no tiene permiso de verlo** |
| 409 | Conflicto (correo ya registrado; el estatus no permite la acción; alguien lo modificó antes) |

Listas paginadas: `?page=0&size=10` → `{ "content": [...], "page": 0, "size": 10, "totalElements": 42, "totalPages": 5 }` (máximo 50 por página).

## Autenticación

| Estado | Ruta | Pública | Recibe | Responde |
| --- | --- | --- | --- | --- |
| ✅ | `POST /auth/login` | sí | `{email, password}` | `200` `{token, tokenType, expiresIn, user}` · `401` |
| ✅ | `POST /auth/register` | sí | `{nombres, apellidoPaterno, apellidoMaterno?, email, password}` (contraseña de 8 a 72 caracteres) | `201` usuario (**siempre rol SOLICITANTE**) · `409` si el correo existe (sin importar mayúsculas) |
| ✅ | `GET /users/me` | no | — | `200` `{id, numeroUsuario, nombres, apellidoPaterno, apellidoMaterno, email, rol}` |
| ✅ | `POST /auth/forgot-password` | sí | `{email}` | **siempre** `200` `{message}`, exista o no el correo. Si la cuenta existe y no está bloqueada, manda el correo con el enlace |
| ✅ | `POST /auth/reset-password` | sí | `{token, newPassword}` (8 a 72 caracteres) | `204` · `400` si el enlace venció (30 min), ya se usó o no existe |
| ⏸ | `PATCH /users/me` | no | datos del perfil | Fuera del alcance de esta entrega: el perfil se muestra de solo lectura |
| ✅ | `POST /users/me/password` | no | `{currentPassword, newPassword}` (8 a 72 caracteres) | `204` · `400` si la actual no coincide o la nueva es igual a la actual |

El token dura 60 minutos. **Cerrar sesión** no tiene ruta: el front borra el token. Un usuario bloqueado recibe `401` aunque su token no haya vencido.
Los usuarios se muestran con `{id, numeroUsuario, nombres, apellidoPaterno, apellidoMaterno, email, rol}` y `rol` vale `SOLICITANTE`, `LIBERADOR`, `AGENTE` o `ADMINISTRADOR`. **El login se queda con el correo.** El `numeroUsuario` es el número público (4001, 4002...); el `id` es interno.

**Recuperar contraseña:** el enlace del correo es `<front>/restablecer.html?token=...`. Es de **un solo uso**, vence a los **30 minutos** y en la base solo se guarda su hash. Pedir un enlace nuevo deja sin efecto los anteriores.

## Folios

Ruta base: `/tickets`. Todas piden token. El folio visible (`TH-0001`) es `folio`; el `id` es el número interno.

| Estado | Ruta | Quién | Recibe | Responde |
| --- | --- | --- | --- | --- |
| ✅ | `POST /tickets` | cualquier rol | `{titulo, descripcion, idCategoria}` (título 1 a 120, descripción 1 a 5000; la prioridad **no** se manda) | `201` folio completo. Nace en **103** con un Liberador asignado, o en **101** si no hay Liberador disponible · `400` datos inválidos o categoría inactiva |
| ✅ | `GET /tickets?scope=MINE&page=0&size=10` | según `scope` | `scope`: `MINE` (los que yo creé, por defecto), `INBOX` (mi bandeja en 103: Liberador), `ASSIGNED` (mis pendientes en 104: agente) o `ALL` (solo Administrador) | `200` lista paginada `{id, folio, titulo, estatusId, estatus, etiquetaSolicitante, prioridad, creador, creadoEn}` · `403` si tu rol no puede ver esa lista |
| ✅ | `GET /tickets/{id}` | quien pueda verlo | — | `200` detalle (incluye `idCreador` e `idCategoria`), con `acciones` (los botones que puedes pulsar ahora), `historial` y `adjuntos` · `404` si no existe **o** no tienes permiso (no se revela que existe) |
| ✅ | `POST /tickets/{id}/actions` | según la acción | `{action, ...}` (ver abajo) | `200` el folio ya actualizado · `400` faltan datos · `403` no te toca esa acción · `404` no lo puedes ver · `409` el folio no está en el estatus que la permite, o alguien lo cambió antes que tú |
| ✅ | `POST /tickets/{id}/attachments` | quien pueda ver el folio | `multipart/form-data` con el campo `file`: JPG, PNG o PDF de hasta 5 MB (máximo 5 por folio) | `201` `{id, nombre, tipo, tamano, subidoPor, creadoEn}` · `400` archivo vacío o de tipo no permitido (se revisa su contenido) · `404` no ve el folio · `409` folio cerrado o cancelado, o ya tiene 5 archivos · `413` pesa más de 5 MB |
| ✅ | `GET /tickets/{id}/attachments/{attachmentId}` | quien pueda ver el folio | — | `200` el archivo, siempre como descarga (`Content-Disposition: attachment`) · `404` si no ve el folio o el archivo no es de ese folio |
| ✅ | `GET /reports/tickets` | **solo Administrador** | — | `200` un archivo Excel (`.xlsx`) como descarga, con la hoja **Folios** (todos los folios y sus fechas, adjuntos y cumplimiento del SLA) y la hoja **Resumen** (totales por estatus, prioridad y categoría, y % de resueltos a tiempo). Fechas en hora del centro de México · `403` cualquier otro rol · `401` sin sesión |
| ✅ | `GET /dashboard` | cualquier rol | — | `200` `{total, abiertos, enAtencion, resueltos, vencidos, paraTi, paraTiEtiqueta, porEstatus[], recientes[]}`. **Solo cuenta los folios que quien pregunta puede ver**: el Administrador, todos; los demás, los que crearon, los de su bandeja o los que tienen asignados. `paraTi` son los que le tocan ahora según su rol. `vencidos` son los abiertos que ya pasaron su límite de resolución |
| ✅ | `GET /categories` | cualquier rol | — | `200` las categorías **activas** `{id, nombre, descripcion}`, por orden alfabético (para el selector de «Nuevo folio») |
| ✅ | `GET /users/agents?excluding={idCreador}` | Liberador, Administrador | — | `200` agentes disponibles `{id, numeroUsuario, nombre, pendientes}`, del que tiene menos pendientes al que más |

**Acciones** (`action`), con el estatus desde el que se pueden hacer y quién:

| `action` | De → A | Quién | Datos |
| --- | --- | --- | --- |
| `RELEASE` | 103 → 104 | Liberador de la bandeja, Administrador | `agentId` (agente disponible y que no sea el creador) |
| `REJECT` | 103 → 102 | Liberador de la bandeja, Administrador | `reason` (1 a 500) |
| `CANCEL_REVIEW` | 103 → 108 | Liberador de la bandeja, Administrador | `reason` (1 a 500) |
| `RESUBMIT` | 102 → 103 | **solo el dueño** | opcionales: `titulo`, `descripcion`, `idCategoria`. Vuelve al mismo Liberador si sigue disponible |
| `RESOLVE` | 104 → 106 | agente asignado, Administrador | `solution` (1 a 2000) |
| `CONFIRM` | 106 → 107 | **solo el dueño** | — |

Cada acción manda su correo (asignado, rechazado, cancelado, resuelto, corregido) y queda en el `historial`.

**Quién puede ver un folio:** el Administrador, todos; cualquiera, los que creó; el Liberador, los de su bandeja; el agente, los que tiene asignados. El solicitante **no** ve quién es el revisor ni el agente, ni los nombres del personal en el historial.

**Por ahora** toda prioridad nace `MEDIA` (sin Gemini). Quedan para después: pedir y dar información (105), reapertura, cancelación por el Administrador y las tareas automáticas.

## Lo que falta documentar

- **Las acciones de los folios** (liberar, rechazar, resolver...): salen de `../negocio/FLUJO_V1.md` §3.
- **Usuarios (administración), vacaciones y categorías.**
- **Métricas del Admin.**
