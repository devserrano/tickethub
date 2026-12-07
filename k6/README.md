# Pruebas de carga con k6

| Script | Qué hace |
| --- | --- |
| `smoke-test.js` | Un usuario revisa que los endpoints principales respondan. |
| `load-test.js` | Hasta 20 usuarios simultáneos consultando folios y creando algunos. |
| `error-test.js` | Verifica que la API responda 401, 400, 403 y 404 donde corresponde. |

Meta: p95 de las respuestas menor a 500 ms y menos de 1 % de errores.

## Cómo correrlos

Con la API arriba (local en `localhost:8080`) y k6 instalado (`brew install k6`):

```bash
k6 run -e EMAIL=usuario@tickethub.local -e PASSWORD=<DEMO_PASSWORD de tu .env> k6/smoke-test.js
k6 run -e EMAIL=usuario@tickethub.local -e PASSWORD=<DEMO_PASSWORD de tu .env> k6/load-test.js
k6 run -e EMAIL=usuario@tickethub.local -e PASSWORD=<DEMO_PASSWORD de tu .env> k6/error-test.js
```

Para probar contra la nube agrega `-e BASE_URL=https://tickethub-production-b2841789.up.railway.app`.
