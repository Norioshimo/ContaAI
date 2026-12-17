---
paths:
  - "backend/**"
  - "frontend/**"
  - "specs/**"
---

# Contexto: usar subagentes para cargar menos tokens

Todo lo que se lee o se ejecuta en la conversación principal queda en el contexto hasta el próximo
`/compact` o `/clear`. Si una tarea solo necesita una **conclusión** y no el contenido completo,
delegarla en un subagente (herramienta `Agent`): el subagente lee lo que haga falta y solo vuelve su
resumen. Esta regla cuenta como pedido explícito del usuario para usar subagentes.

## Cuándo usar un subagente
- **Explorar el código**: ubicar dónde está algo, qué patrón siguen los módulos existentes o qué
  archivos toca un cambio. Usar `Explore` y pedir rutas `archivo:línea` y un resumen breve.
- **Correr la suite de tests o el build** (`mvnw test`, `bun run build`, `bun run lint`): usar
  `general-purpose` y pedir solo el total y, si hay fallos, el test, el error y su causa, sin logs.
- **Leer documentos largos** (una spec entera, documentación externa, logs) cuando solo hace falta
  una parte: pedir el extracto o el resumen de lo que interesa.
- **Revisar** lo implementado contra la spec o las reglas: pedir la lista de desvíos.
- **Tareas independientes en paralelo**: varios subagentes en el mismo mensaje.

## Cuándo no
- Para editar un archivo: hay que leerlo en la conversación principal (la herramienta `Edit` lo exige).
- Lecturas puntuales de uno o dos archivos chicos: delegarlas cuesta más de lo que ahorra.
- Decisiones que dependen del detalle de lo leído: leerlo directamente.

## Cómo pedirle el trabajo
- Dar el contexto necesario en el prompt: el subagente no ve esta conversación (salvo `fork`).
- Pedir un formato de respuesta corto y concreto (lista, `archivo:línea`, máximo N líneas).
- No volver a leer en la conversación principal lo que el subagente ya resumió, salvo para editarlo.

## Además, en la conversación principal
- No leer las reglas de `.claude/rules/`: se cargan solas al tocar cada carpeta.
- Leer archivos con `offset`/`limit` o buscar con `Grep` en lugar de volcarlos completos.
- Filtrar la salida de comandos ruidosos (Maven, Spring, Testcontainers) a las líneas que importan.
- Sugerir al usuario `/compact` a mitad de una tarea larga y `/clear` entre specs.
