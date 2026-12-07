# TicketHub

Mesa de ayuda web. Una persona reporta un problema (un **folio**), un **Liberador** lo revisa y lo asigna a un **agente**, el agente lo resuelve y quien lo reportó confirma la solución. Todo queda registrado: quién hizo qué, cuándo, con tiempos de atención (SLA), archivos adjuntos y avisos por correo.

Proyecto final de **Sistemas de la Información** — FES Aragón, UNAM. Autor: Diego Serrano García.

| | |
| --- | --- |
| **Sistema en línea** | <https://devserrano.github.io/tickethub-web/login.html> |
| **API** | <https://tickethub-production-b2841789.up.railway.app> (salud: `/actuator/health`) |
| **Código del back** | <https://github.com/devserrano/tickethub> (este repositorio) |
| **Código del front** | <https://github.com/devserrano/tickethub-web> |

## ¿Qué hace?

**El recorrido de un folio** (el que se muestra en la demo):

1. **Ana (solicitante)** crea un folio con asunto, categoría y descripción, y puede adjuntar un archivo. Le llega un correo.
2. El sistema lo manda a la bandeja del **Liberador** con menos folios (reparto parejo) y le avisa por correo.
3. **Luis (Liberador)** lo revisa: lo **libera** a un agente, lo **rechaza** pidiendo una corrección (con motivo) o lo **cancela**.
4. **Aldo (agente)** lo ve en «Mis pendientes» y lo **resuelve** con una solución.
5. **Ana** lo **confirma** y el folio queda cerrado. Si lo habían rechazado, lo corrige y vuelve a la bandeja.
6. El **Administrador** ve todo, y descarga un **reporte en Excel**.

**Qué puede hacer cada rol**

| Rol | Ve | Puede |
| --- | --- | --- |
| **Solicitante** | Sus folios | Crear, adjuntar, corregir un folio rechazado, confirmar la solución |
| **Liberador** | Los de su bandeja y los que creó | Liberar a un agente, rechazar, cancelar |
| **Agente** | Los que tiene asignados y los que creó | Resolver |
| **Administrador** | Todos | Todo lo del Liberador y el agente, ver todos los folios y descargar el reporte |

Cualquier rol puede crear folios, ver su dashboard, cambiar su contraseña y recuperarla por correo.

**Funciones principales**

- Autenticación con **JWT**, contraseñas con **BCrypt**, bloqueo de cuentas y roles con permisos.
- **Flujo de estatus** con historial de cada paso y los botones de acción que cada rol puede pulsar en cada estatus.
- **Archivos adjuntos** (JPG, PNG o PDF de hasta 5 MB, máximo 5 por folio), guardados en la base de datos.
- **Correo**: recuperar contraseña, folio creado, folio en tu bandeja, asignado, rechazado, cancelado y resuelto.
- **Reporte en Excel** (`.xlsx`) con todos los folios y un resumen por estatus, prioridad, categoría y cumplimiento del SLA.
- **Dashboard** con datos reales según el rol, y **Mi perfil** con cambio de contraseña.
- Cuando dos personas actúan a la vez sobre el mismo folio, gana la primera y la segunda recibe un aviso claro (`409`).

## Diagramas

### 1. Flujo del proceso

Diseño completo del flujo. Lo construido es la **versión 1**; lo marcado como versión 2 (Gemini, recálculo de SLA, estatus 105, reapertura y tareas automáticas) quedó diseñado pero fuera de esta entrega.

![Diagrama de flujo de TicketHub](docs/diagramas/flujo-tickethub.png)

### 2. Arquitectura y despliegue

```mermaid
flowchart LR
    U["Navegador<br/>(Solicitante, Liberador,<br/>Agente o Administrador)"]
    subgraph GH["GitHub Pages"]
        F["Front estático<br/>HTML + Tailwind + JS"]
    end
    subgraph RW["Railway"]
        A["API REST<br/>Spring Boot 3.5 / Java 21"]
        D[("MySQL 8.4<br/>folios, usuarios,<br/>trackeo y adjuntos")]
    end
    B["Brevo<br/>(API de correo)"]
    M["Bandeja del destinatario"]

    U -->|"1. descarga las pantallas"| F
    U -->|"2. HTTPS + token JWT"| A
    A -->|"JPA / JDBC + Flyway"| D
    A -->|"3. correo, después de guardar<br/>y en segundo plano"| B
    B --> M
```

En local, el correo no sale a internet: va a **Mailpit** (una bandeja de prueba en Docker).

### 3. Estados de un folio

Los ids (101 a 108) son los de la tabla `estatus`.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> E101: Solicitante crea el folio
    E101: 101 Enviado
    E102: 102 Necesita corrección
    E103: 103 En liberación
    E104: 104 En proceso
    E106: 106 Resuelto
    E107: 107 Cerrado
    E108: 108 Cancelado

    E101 --> E103: El sistema lo asigna a un Liberador
    E103 --> E104: Liberador lo libera a un agente
    E103 --> E102: Liberador rechaza (con motivo)
    E103 --> E108: Liberador cancela (con motivo)
    E102 --> E103: Solicitante corrige y reenvía
    E104 --> E106: Agente da la solución
    E106 --> E107: Solicitante confirma
    E107 --> [*]
    E108 --> [*]
```

Cada flecha es una acción de `POST /tickets/{id}/actions` y solo la puede hacer el rol que le toca.
Sigue diseñado en `docs/negocio/` pero **fuera de esta entrega**: pedir información al solicitante (105), reapertura, cierre y cancelación automáticos por tiempo, y la prioridad con Gemini.

### 4. Modelo entidad-relación

Las 15 tablas y 4 vistas que crean las migraciones de Flyway. El código fuente del diagrama está en [`docs/diagramas/er-tickethub.txt`](docs/diagramas/er-tickethub.txt) y el diseño tabla por tabla en `docs/datos/BASE_DE_DATOS.md`. Las tablas `comentarios`, `bitacoraAdministrativa`, `folioCambios` y `vacaciones` están creadas para la versión 2 y esta entrega no las usa.

![Modelo entidad-relación de TicketHub](docs/diagramas/er-tickethub.png)

### 5. Secuencia: crear un folio

```mermaid
sequenceDiagram
    actor S as Solicitante
    participant F as Front (Pages)
    participant A as API (Spring Boot)
    participant DB as MySQL
    participant E as EmailService
    participant B as Brevo

    S->>F: llena asunto, categoría y descripción
    F->>A: POST /tickets (token JWT)
    A->>A: valida el token, el rol y los datos
    A->>DB: guarda folio, detalle y primer paso (101)
    A->>DB: elige al Liberador con menos folios y lo asigna (103)
    A->>DB: COMMIT (todo o nada)
    A-->>F: 201 con el folio
    A-)E: después de guardar, en segundo plano
    E->>B: correo al solicitante y al Liberador
    Note over A,B: si el correo falla, el folio ya está guardado
```

## Tecnologías

| Capa | Tecnología |
| --- | --- |
| Backend | Java 21, Spring Boot 3.5, Maven |
| Seguridad | Spring Security, JWT (JJWT), BCrypt |
| Datos | MySQL 8.4, Spring Data JPA, JDBC, Flyway (migraciones) |
| Correo | Spring Mail + plantillas Thymeleaf; Mailpit en local, API de Brevo en producción |
| Reporte | Apache POI (Excel) |
| Pruebas | JUnit 5, Mockito, AssertJ, Postman y Newman, k6 |
| Front | HTML, Tailwind CSS (CDN) y JavaScript sin framework |
| Infra | Docker y docker compose, GitHub Actions (CI), Railway (back y base) y GitHub Pages (front) |

## Cómo ponerlo a andar en tu computadora

**Requisitos:** JDK 21, Maven 3.9+ (o IntelliJ), Docker Desktop y Python 3 (solo para servir el front).

**1. Clona los dos repositorios, uno junto al otro:**

```bash
git clone https://github.com/devserrano/tickethub.git
git clone https://github.com/devserrano/tickethub-web.git
cd tickethub
```

**2. Crea tu archivo `.env`** (no se sube a Git) y cambia todo lo que diga `CAMBIAR` por contraseñas tuyas:

```bash
cp .env.example .env
```

Las que importan: `DB_PASSWORD`, `DB_ROOT_PASSWORD`, `JWT_SECRET` (mínimo 32 caracteres), `ADMIN_PASSWORD` y `DEMO_PASSWORD`.

**3. Levanta la base de datos y la bandeja de correos de prueba:**

```bash
docker compose up -d mysql mailpit
docker compose ps        # espera a que mysql diga "healthy" (~20 segundos)
```

**4. Arranca la API** (con el directorio de trabajo en la raíz del proyecto, para que lea el `.env`):

```bash
mvn spring-boot:run
```

Al arrancar, Flyway crea las tablas y la app crea los usuarios de prueba.

**5. Sirve el front** en otra terminal:

```bash
cd ../tickethub-web
python3 -m http.server 5173
```

**6. Abre <http://localhost:5173/login.html>.** El front detecta que está en `localhost` y usa tu API local.

| Qué | Dirección |
| --- | --- |
| Sistema | http://localhost:5173/login.html |
| API | http://localhost:8080 |
| Estado de la API | http://localhost:8080/actuator/health |
| Correos de prueba (Mailpit) | http://localhost:8025 |
| Documentación Swagger | http://localhost:8080/swagger-ui.html (solo si pones `SWAGGER_ENABLED=true` en tu `.env`) |

**Usuarios de prueba** (la contraseña es la de tu `.env`):

| Correo | Rol | Contraseña |
| --- | --- | --- |
| `admin@tickethub.local` | Administrador | `ADMIN_PASSWORD` |
| `liberador@tickethub.local` | Liberador | `DEMO_PASSWORD` |
| `agente@tickethub.local` | Agente | `DEMO_PASSWORD` |
| `usuario@tickethub.local` | Solicitante | `DEMO_PASSWORD` |

También puedes registrarte desde la pantalla: todo registro nace como **Solicitante**. Los correos que manda el sistema (recuperar contraseña, folio creado…) los ves en Mailpit.

### Todo dockerizado (la API también en un contenedor)

```bash
docker compose --profile app up -d --build
```

Levanta MySQL, Mailpit y la API (<http://localhost:8080>). Sigue haciendo falta el paso 5 para el front.

### Comandos útiles

```bash
docker compose ps                 # qué está corriendo
docker compose logs -f mysql      # logs de la base
docker compose stop               # pausar (no se pierde nada)
docker compose down -v            # BORRA todo, incluida la base (se recrea al volver a arrancar)
mvn test                          # las pruebas
```

### Problemas comunes

| Síntoma | Causa y solución |
| --- | --- |
| La API no arranca y dice que falta `JWT_SECRET` | No copiaste `.env.example` a `.env`, o la API no corre desde la raíz del proyecto |
| `Connection refused` a MySQL | La base aún no está `healthy`, o `DB_PORT` del `.env` no es el del contenedor |
| El front dice «No se pudo conectar con el servidor» | La API no está corriendo en el puerto 8080, o abriste el front con una dirección distinta de `localhost:5173` (CORS) |
| No entras con `ADMIN_PASSWORD` | Los usuarios de prueba se crean **la primera vez** con la contraseña de ese momento. Si la cambiaste después, borra la base con `docker compose down -v` y vuelve a arrancar |
| No llegan correos | En local abre Mailpit (puerto 8025): ahí caen, no salen a internet |

## Pruebas

**Unitarias (JUnit 5):**

```bash
mvn test        # pruebas unitarias
mvn verify      # lo mismo que corre el CI
```

Cubren las reglas de permisos del flujo (quién puede cada acción en cada estatus), el reparto a Liberadores, las reglas de los archivos adjuntos (tipo por contenido, nombre, tamaño), la generación del Excel, el cambio de contraseña y el envío por la API de Brevo. **GitHub Actions** las corre en cada *pull request*.

**Postman:** la colección y el entorno local están en [`postman/`](postman/README.md). La carpeta **Flujo Completo** recorre un folio de punta a punta con pruebas automáticas en cada petición:

```bash
newman run postman/TicketHub.postman_collection.json -e postman/local.postman_environment.json --folder "Flujo Completo" --env-var solicitantePassword=<DEMO_PASSWORD> --env-var adminPassword=<ADMIN_PASSWORD>
```

**Carga (k6):** tres scripts en [`k6/`](k6/README.md): humo, carga y errores, con la meta de p95 menor a 500 ms.

```bash
k6 run -e EMAIL=usuario@tickethub.local -e PASSWORD=<DEMO_PASSWORD> k6/smoke-test.js
```

## Despliegue

| Pieza | Dónde | Cómo se despliega |
| --- | --- | --- |
| Front | GitHub Pages (rama `integracion` de `tickethub-web`) | Automático al fusionar |
| API y base | Railway (rama `integracion` de este repositorio) | Automático al fusionar |
| Correo | API de Brevo | Railway **bloquea el SMTP saliente** en los planes gratis, por eso allá se usa la API (HTTPS) |

**Variables de entorno de la API en Railway:** `DB_*` (referencias al servicio MySQL), `JWT_SECRET`, `ADMIN_PASSWORD`, `DEMO_PASSWORD`, `FRONTEND_URL` (orígenes permitidos por CORS, separados por coma), `FRONTEND_PUBLIC_URL` (dirección de los enlaces de los correos), `MAIL_PROVIDER=brevo-api`, `BREVO_API_KEY` y `MAIL_FROM` (un remitente verificado en Brevo). El detalle de cada una está en `.env.example` y en `docs/guias/LEVANTAR_BASE_DE_DATOS.txt`.

## Seguridad

- Contraseñas con BCrypt; el token JWT dura 60 minutos y un usuario **bloqueado pierde el acceso al instante**, aunque su token siga vigente.
- La API **no arranca** sin `JWT_SECRET`: no hay un secreto de respaldo en el código. Swagger está apagado salvo que se active.
- Un folio que no puedes ver responde **404**, igual que si no existiera.
- **Recuperar contraseña:** responde siempre igual, exista o no el correo; el enlace es de un solo uso, vence a los 30 minutos y en la base solo se guarda su *hash*.
- **Archivos:** el tipo se decide por el **contenido** del archivo, no por su extensión; el nombre se limpia y la descarga es siempre como archivo, nunca se abre dentro de la página.
- Todo texto que escribe una persona se muestra como **texto** (no como HTML) y en el Excel se guarda como texto, nunca como fórmula.
- Las acciones del flujo se validan en el servidor (rol, dueño y estatus); los botones del front solo muestran lo que el servidor permite.

## Documentación

Todo está en `docs/` y cada cosa vive en un solo lugar:

| Carpeta | Contenido |
| --- | --- |
| `docs/PLAN_ENTREGA.md` | Qué se pidió, qué se hizo y qué quedó fuera |
| `docs/negocio/` | Reglas de negocio numeradas, el flujo y sus transiciones |
| `docs/datos/BASE_DE_DATOS.md` | Diseño de cada tabla, con las pruebas que se le hicieron |
| `docs/api/CONTRATO_API.md` | Todas las rutas de la API: qué recibe y qué responde |
| `docs/guias/` | Guía paso a paso para levantar el entorno |
| `docs/diagramas/` | Diagrama de flujo, modelo entidad-relación (imagen y código fuente) |
| `docs/TicketHub-Documentacion.docx` | Documento completo del proyecto |
| `docs/TicketHub-Presentacion.pptx` | Presentación |

## Estructura del proyecto

Arquitectura **por capas**: `controller` → `service` → `repository` → base de datos.

```
src/main/java/com/tickethub
├── config/        # CORS, correo asíncrono, propiedades y los usuarios de prueba (DataSeeder)
├── controller/    # rutas REST: reciben, validan y delegan; sin lógica
├── dto/           # lo que entra (request) y lo que sale (response) de la API
├── email/         # envío de correos: servicio, transportes (SMTP y Brevo) y mensajes
├── entity/        # tablas mapeadas con JPA
├── enums/         # roles, estatus, prioridades y acciones del flujo
├── exception/     # errores propios y manejador global (formato uniforme)
├── mapper/        # entidad ↔ DTO
├── repository/    # acceso a datos
├── report/        # el reporte de Excel
├── security/      # JWT, filtro de autenticación y reglas de acceso
├── service/       # lógica de negocio: reglas del flujo, permisos, reparto, adjuntos, dashboard
└── util/          # utilidades pequeñas

src/main/resources
├── application.yml
├── db/migration/  # V1 (esquema), V2 (catálogos), V3 (adjuntos)
└── templates/email/

src/test/java/    # pruebas, mismo árbol de paquetes
docs/  postman/  k6/
```

## Alcance

Esta entrega se concentra en que **el flujo de punta a punta funcione y esté bien protegido**. Quedan diseñadas, y documentadas en `docs/negocio/`, pero **no construidas**: la prioridad automática con Gemini, pedir información al solicitante (105), la reapertura, las tareas automáticas por tiempo, la redistribución por vacaciones, los comentarios dentro del folio y las pantallas de administración de usuarios.
