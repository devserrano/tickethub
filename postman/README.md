# Pruebas con Postman

| Archivo | Qué es |
| --- | --- |
| `TicketHub.postman_collection.json` | La colección: las rutas de la API y la carpeta **Flujo Completo** |
| `local.postman_environment.json` | Entorno "TicketHub Local" (`http://localhost:8080`) |
| `archivos/prueba.pdf` | PDF de prueba para subir como adjunto |

## Cómo usarlo

1. En Postman, importa los dos archivos `.json`.
2. Elige el entorno **TicketHub Local** y llena las dos contraseñas: `solicitantePassword` (la `DEMO_PASSWORD` de tu `.env`, que usan solicitante, liberador y agente) y `adminPassword` (la `ADMIN_PASSWORD`).
3. En los ajustes de Postman, pon como carpeta de trabajo (working directory) esta carpeta `postman/`, para que encuentre `archivos/prueba.pdf`.
4. Levanta la API local (ver el [README principal](../README.md)).

## Flujo Completo

Recorre un folio de principio a fin y cada petición tiene pruebas automáticas (`pm.test`). Los datos se pasan de una petición a otra con variables del entorno:

1. Inicio de sesión de los cuatro roles. Cada token se guarda en el entorno.
2. El solicitante crea un folio. El `ticketId` y el `folio` se guardan.
3. El liberador consulta los agentes disponibles (`agenteId`) y libera el folio.
4. El agente escribe la solución.
5. El solicitante confirma y el folio queda cerrado.
6. El administrador descarga el reporte Excel.

Se corre con el Runner de Postman (Run collection, carpeta Flujo Completo) o por consola:

```bash
newman run postman/TicketHub.postman_collection.json -e postman/local.postman_environment.json --folder "Flujo Completo" --env-var solicitantePassword=<DEMO_PASSWORD> --env-var adminPassword=<ADMIN_PASSWORD>
```

Los tokens duran 60 minutos; si la colección da 401, vuelve a correr los inicios de sesión.
