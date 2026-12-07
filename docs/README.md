# Documentación de TicketHub

**Regla de oro:** cada cosa vive en **un solo lugar**. Si algo cambia, se cambia primero en su documento y después en el código. Si un documento queda repetido o desactualizado, **se elimina**.

## Dónde está cada cosa

| Carpeta | Documento | Qué guarda | Es la fuente de verdad de... |
| --- | --- | --- | --- |
| `negocio/` | [`REGLAS_DE_NEGOCIO.md`](negocio/REGLAS_DE_NEGOCIO.md) | Todas las reglas, numeradas (`REV-09`, `SLA-05`...), con su estado y la **bitácora de decisiones** | **Qué debe cumplir el sistema** |
| `negocio/` | [`FLUJO_V1.md`](negocio/FLUJO_V1.md) | Estatus, las 16 transiciones (quién, datos, validaciones, efectos, correos), permisos por estatus, SLA, correos, pruebas de aceptación y orden de construcción | **Cómo funciona el flujo** |
| `negocio/` | [`FLUJO_DIAGRAMA.md`](negocio/FLUJO_DIAGRAMA.md) | Leyenda, diagrama de estados y lo que falta pulir en el dibujo | **El dibujo** |
| `datos/` | [`BASE_DE_DATOS.md`](datos/BASE_DE_DATOS.md) | Convenciones, estado de cada tabla, las tablas en revisión y las preguntas abiertas | **La base de datos** |
| `api/` | [`CONTRATO_API.md`](api/CONTRATO_API.md) | Las rutas ya construidas y las que siguen | **Lo que el front puede llamar** |
| `guias/` | [`LEVANTAR_BASE_DE_DATOS.txt`](guias/LEVANTAR_BASE_DE_DATOS.txt) | Paso a paso para que cada quien levante su base local | **Cómo arrancar el entorno** |
| (raíz) | [`PLAN_ENTREGA.md`](PLAN_ENTREGA.md) | Obligatorios del profesor, alcance acordado, qué falta y el orden para terminar | **Qué se hace y cuándo** |

## Cómo se relacionan

```
REGLAS_DE_NEGOCIO ──► FLUJO_V1 ──► FLUJO_DIAGRAMA
        │                │
        ▼                ▼
  BASE_DE_DATOS ──► CONTRATO_API ──► código y pruebas
```

Las reglas mandan. El flujo las aplica, el dibujo lo explica, la base de datos las guarda y la API las expone.

## Normas para no acumular basura

1. **No se crea un documento nuevo** sin agregarlo a esta tabla. Si no cabe en ninguno, se pregunta antes.
2. Lo que se descarta **se borra**: no se deja un "histórico". La bitácora de decisiones de `REGLAS_DE_NEGOCIO.md` guarda el *por qué* de cada cambio.
3. Lo provisional se marca con ⏳ y se resuelve o se elimina.
4. Los borradores y vistas previas viven **fuera del proyecto** (en una carpeta temporal), no aquí.
5. Un dato (por ejemplo, las horas de SLA) se escribe en **un solo documento**; los demás lo mencionan, no lo copian.

## Otros documentos

- [`TicketHub-Documentacion.docx`](TicketHub-Documentacion.docx): documento completo del proyecto (qué es, diagramas, cómo correrlo, pruebas, despliegue).
- [`TicketHub-Presentacion.pptx`](TicketHub-Presentacion.pptx): presentación.
- [`diagramas/`](diagramas/): diagrama de flujo, modelo entidad-relación y el código fuente de este último.
