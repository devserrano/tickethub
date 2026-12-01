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
| 🔨 | `POST /auth/forgot-password` | sí | `{email}` | **siempre** `200` y manda el correo con el enlace |
| 🔨 | `POST /auth/reset-password` | sí | `{token, newPassword}` | `204` · `400` si el token venció o ya se usó |
| 🔨 | `PATCH /users/me` | no | datos del perfil | `200` usuario |
| 🔨 | `POST /users/me/password` | no | `{currentPassword, newPassword}` | `204` · `400` si la actual no coincide |

El token dura 60 minutos. **Cerrar sesión** no tiene ruta: el front borra el token. Un usuario bloqueado recibe `401` aunque su token no haya vencido.
Los usuarios se muestran con `{id, numeroUsuario, nombres, apellidoPaterno, apellidoMaterno, email, rol}` y `rol` vale `SOLICITANTE`, `LIBERADOR`, `AGENTE` o `ADMINISTRADOR`. **El login se queda con el correo.** El `numeroUsuario` es el número público (4001, 4002...); el `id` es interno.

## Lo que falta documentar

- **Folios y sus acciones:** salen de `../negocio/FLUJO_V1.md` §3.
- **Usuarios (administración), vacaciones y categorías.**
- **Métricas del Admin.**
