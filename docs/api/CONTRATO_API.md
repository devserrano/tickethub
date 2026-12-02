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
| 🔨 | `PATCH /users/me` | no | datos del perfil | `200` usuario |
| 🔨 | `POST /users/me/password` | no | `{currentPassword, newPassword}` | `204` · `400` si la actual no coincide |

El token dura 60 minutos. **Cerrar sesión** no tiene ruta: el front borra el token. Un usuario bloqueado recibe `401` aunque su token no haya vencido.
Los usuarios se muestran con `{id, numeroUsuario, nombres, apellidoPaterno, apellidoMaterno, email, rol}` y `rol` vale `SOLICITANTE`, `LIBERADOR`, `AGENTE` o `ADMINISTRADOR`. **El login se queda con el correo.** El `numeroUsuario` es el número público (4001, 4002...); el `id` es interno.

**Recuperar contraseña:** el enlace del correo es `<front>/restablecer.html?token=...`. Es de **un solo uso**, vence a los **30 minutos** y en la base solo se guarda su hash. Pedir un enlace nuevo deja sin efecto los anteriores.

## Folios

Ruta base: `/tickets`. Todas piden token. El folio visible (`TH-0001`) es `folio`; el `id` es el número interno.

| Estado | Ruta | Quién | Recibe | Responde |
| --- | --- | --- | --- | --- |
| ✅ | `POST /tickets` | cualquier rol | `{titulo, descripcion, idCategoria}` (título 1 a 120, descripción 1 a 5000; la prioridad **no** se manda) | `201` folio completo. Nace en **103** con un Liberador asignado, o en **101** si no hay Liberador disponible · `400` datos inválidos o categoría inactiva |
| ✅ | `GET /tickets/mine?page=0&size=10` | cualquier rol | — | `200` lista paginada de **los folios que yo creé**: `{id, folio, titulo, estatusId, estatus, etiquetaSolicitante, prioridad, creadoEn}` |
| ✅ | `GET /tickets/{id}` | quien pueda verlo | — | `200` detalle · `404` si no existe **o** no tiene permiso (no se revela que existe) |

**Quién puede ver un folio:** el Administrador, todos; cualquiera, los que creó; el Liberador, los de su bandeja; el agente, los que tiene asignados. El solicitante **no** ve quién es el revisor ni el agente (`numeroRevisor` y `numeroAgente` salen vacíos).

**Por ahora** toda prioridad nace `MEDIA` (sin Gemini). Las acciones del flujo (liberar, rechazar, resolver, confirmar...) siguen en construcción.

## Lo que falta documentar

- **Las acciones de los folios** (liberar, rechazar, resolver...): salen de `../negocio/FLUJO_V1.md` §3.
- **Usuarios (administración), vacaciones y categorías.**
- **Métricas del Admin.**
