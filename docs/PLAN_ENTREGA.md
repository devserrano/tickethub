# Plan de entrega

**Entrega:** 9 de diciembre de 2026.
**Calificación:** proyecto 60 %, documentación 10 %, presentación 30 % (cámara encendida; el profesor hace de cliente "tóxico" e intenta romper el sistema). La calificación es **individual**: preguntan sobre el código y piden cambios simples (un letrero, una imagen, una consulta a la base, una prueba de K6 o Postman). Debe funcionar **en la computadora de cada integrante**.

## Obligatorios del profesor
| Requisito | Estado |
| --- | --- |
| Desplegado en la nube (o dockerizado si es local) | ✅ Back y base en Railway, front en GitHub Pages |
| Código en GitHub | ✅ |
| Un reporte en PDF, Excel o Word | ✅ Excel con todos los folios y un resumen, botón del Administrador |
| Guardar un archivo (foto o PDF) | ✅ Adjuntos del folio (JPG, PNG o PDF de hasta 5 MB), con validación del contenido |
| Notificación por correo | ✅ Funcionando en Railway con la API de Brevo (el SMTP está bloqueado allá) |
| Set de pruebas en Postman | ✅ Colección y entorno local en `postman/` |
| Set de pruebas en K6 | ✅ Scripts de humo, carga y errores en `k6/` |
| README con qué es, 3 diagramas y cómo correrlo | ✅ `README.md` |

## Alcance acordado (solo lo necesario para mostrar el flujo)
Guion de la demo: **Ana** (solicitante) crea un folio y adjunta un archivo → **Luis** (Liberador) lo libera a un agente → **Aldo** (agente) lo resuelve → **Ana** lo confirma → el **Admin** descarga el reporte. Más intentos de romperlo (permisos, datos inválidos).

Pantallas: **Nuevo folio**, **Lista de folios** (cambia según el rol), **Detalle** (con los botones de acción según el rol), botón de **reporte**.
Fuera de alcance (versión 2): notificaciones en la app, métricas, vacaciones, Gemini, trabajos automáticos y reapertura. Las tablas que no se usen (`vacaciones`, `bitacoraAdministrativa`, `folioCambios`, `comentarios`) quedan como diseño listo.

## Hecho
Cuentas y roles · base de datos (14 tablas, 4 vistas) · despliegue · todo el flujo del folio en el back (crear, liberar, rechazar, cancelar, corregir, resolver, confirmar) con permisos y pruebas · recuperar contraseña · correos en producción · pantallas Lista, Nuevo folio y Detalle con botones de acción (probadas con los 4 roles) · Dashboard con datos reales y Mi perfil con cambio de contraseña.
