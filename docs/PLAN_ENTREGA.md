# Plan de entrega

**Entrega:** 8 y 10 de diciembre de 2026 (por confirmar con el profesor; contar con el **8**).
**Calificación:** proyecto 60 %, documentación 10 %, presentación 30 % (cámara encendida; el profesor hace de cliente "tóxico" e intenta romper el sistema). La calificación es **individual**: preguntan sobre el código y piden cambios simples (un letrero, una imagen, una consulta a la base, una prueba de K6 o Postman). Debe funcionar **en la computadora de cada integrante**.

## Obligatorios del profesor
| Requisito | Estado |
| --- | --- |
| Desplegado en la nube (o dockerizado si es local) | ✅ Back y base en Railway, front en GitHub Pages |
| Código en GitHub | ✅ |
| Un reporte en PDF, Excel o Word | ✅ Excel con todos los folios y un resumen, botón del Administrador |
| Guardar un archivo (foto o PDF) | ✅ Adjuntos del folio (JPG, PNG o PDF de hasta 5 MB), con validación del contenido |
| Notificación por correo | ✅ Funcionando en Railway con la API de Brevo (el SMTP está bloqueado allá) |
| Set de pruebas en Postman | ❌ |
| Set de pruebas en K6 | ❌ |
| README con qué es, 3 diagramas y cómo correrlo | 🟡 Hay documentación en `docs/`; falta unirla en el README |

## Alcance acordado (solo lo necesario para mostrar el flujo)
Guion de la demo: **Ana** (solicitante) crea un folio y adjunta un archivo → **Luis** (Liberador) lo libera a un agente → **Aldo** (agente) lo resuelve → **Ana** lo confirma → el **Admin** descarga el reporte. Más intentos de romperlo (permisos, datos inválidos).

Pantallas: **Nuevo folio**, **Lista de folios** (cambia según el rol), **Detalle** (con los botones de acción según el rol), botón de **reporte**, y, si se decide, **Usuarios** (cambiar rol y bloquear, solo Admin, unas 3 h).
Fuera de alcance: dashboard real, categorías, notificaciones en la app, métricas, vacaciones, Gemini, trabajos automáticos y reapertura. Las tablas que no se usen (`vacaciones`, `bitacoraAdministrativa`, `folioCambios`, `comentarios`) quedan como diseño listo.

## Hecho
Cuentas y roles · base de datos (14 tablas, 4 vistas) · despliegue · todo el flujo del folio en el back (crear, liberar, rechazar, cancelar, corregir, resolver, confirmar) con permisos y pruebas · recuperar contraseña · correos en producción · pantallas Lista, Nuevo folio y Detalle con botones de acción (probadas con los 4 roles) · Dashboard con datos reales y Mi perfil con cambio de contraseña.

## Para comenzar mañana, en este orden
1. **Commitear lo pendiente** (back en `feature/folios`, front en `feature/recuperar-contrasena`) y fusionar el PR #5 de seguridad.
2. **Acciones del flujo** con el motor `TicketWorkflow`: `RELEASE` (con agente), `REJECT`, `RESOLVE` y `CONFIRM`, cada una con su validación de rol y de estatus, su correo y sus pruebas.
3. **Listas por rol**: bandeja del Liberador, pendientes del agente, mis folios y todos (Admin).
4. ~~Pantallas (Nuevo folio, Lista, Detalle con acciones)~~ ✅ hechas; falta el botón de reporte.
5. **Adjuntos** y **reporte en Excel**.
6. **Postman y K6** (que los escriba Diego con guía: es lo que preguntan en la defensa).
7. **README con 3 diagramas** y cómo correr el proyecto en local.
8. **Presentación y ensayo** (30 % de la nota).
9. Colchón: pruebas, errores y despliegue final.

## Pendientes de Diego
- Confirmar con el profesor la **fecha exacta** y si los obligatorios aplican trabajando solo.
- Crear la **cuenta de Brevo**, verificar un remitente, generar la clave SMTP y poner las variables en Railway (ver `guias/LEVANTAR_BASE_DE_DATOS.txt`, sección 8).
- Cambiar en Railway `JWT_SECRET`, `ADMIN_PASSWORD`, `DEMO_PASSWORD` y la contraseña de root de MySQL (se vieron en capturas).
- Decidir si se incluye la pantalla de **Usuarios** para el Admin.
- Revisar en Railway quién más es miembro del proyecto.
