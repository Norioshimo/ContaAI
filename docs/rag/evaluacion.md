# Evaluación manual del RAG

Set inicial para probar `POST /api/v1/questions` y calibrar `RAG_MIN_SCORE` y `RAG_TOP_K`. Los documentos de
[`demo/`](demo/) son ficticios y no contienen datos sensibles.

## Preparación

1. Definir `GEMINI_API_KEY` en `.env` y levantar la base y el backend.
2. Con un usuario ADMIN o MANAGER, cargar los dos archivos de `demo/` en una empresa sin otros documentos.
3. Esperar a que ambos queden en `COMPLETED`.

## Preguntas

| # | Pregunta | Respuesta esperada | Fuente | `grounded` |
| --- | --- | --- | --- | --- |
| 1 | ¿Cuándo vence la declaración del IVA? | El día 12 del mes siguiente (o el siguiente día hábil) | calendario-tributario.txt | true |
| 2 | ¿Qué día se pagan las retenciones en la fuente? | El día 10 de cada mes | calendario-tributario.txt | true |
| 3 | ¿Hasta cuándo se presenta el impuesto a la renta? | Hasta el 15 de abril | calendario-tributario.txt | true |
| 4 | ¿En qué plazo entregamos el comprobante de retención al proveedor? | 5 días desde la emisión de la factura | calendario-tributario.txt | true |
| 5 | ¿De cuánto es el fondo de caja chica y cuándo se repone? | 500 dólares; se repone al bajar de 100 | politica-de-gastos.txt | true |
| 6 | ¿Cuál es el pago máximo con caja chica? | 40 dólares | politica-de-gastos.txt | true |
| 7 | ¿Cuánto son los viáticos diarios dentro del país? | 60 dólares | politica-de-gastos.txt | true |
| 8 | ¿Qué se necesita para una compra de 3000 dólares? | Tres cotizaciones y aprobación del gerente general | politica-de-gastos.txt | true |
| 9 | ¿Qué día se paga a los proveedores? | Los viernes, con facturas recibidas hasta el miércoles | politica-de-gastos.txt | true |
| 10 | ¿Quién prepara la declaración del impuesto a la renta? | La jefatura de contabilidad | calendario-tributario.txt | true |
| 11 | ¿Quién ganó el mundial 2022? | Respuesta fija sin contexto | — | false |
| 12 | ¿Cuántos días de vacaciones tienen los empleados? | Respuesta fija sin contexto | — | false |

## Cómo calibrar

- Si preguntas de la 1 a la 10 devuelven `grounded: false`, bajar `RAG_MIN_SCORE`.
- Si la 11 o la 12 llegan al modelo (se ve en el consumo de la API en Google AI Studio), subirlo.
- Anotar en cada corrida la fecha, el modelo, los valores usados y los aciertos.

| Fecha | Modelo | `RAG_MIN_SCORE` | `RAG_TOP_K` | Aciertos | Notas |
| --- | --- | --- | --- | --- | --- |
