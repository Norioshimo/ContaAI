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
- **Correr tests o el build** (`mvnw test`, `bun run build`, `bun run lint`): siempre en un
  subagente, con las reglas de la sección siguiente.
- **Leer documentos largos** (una spec entera, documentación externa, logs) cuando solo hace falta
  una parte: pedir el extracto o el resumen de lo que interesa.
- **Revisar** lo implementado contra la spec o las reglas: pedir la lista de desvíos.
- **Tareas independientes en paralelo**: varios subagentes en el mismo mensaje.

## Tests y build: solo cuando hace falta, con Sonnet
Correr la suite cuesta minutos (Testcontainers) y tokens. Nunca se ejecuta en la conversación principal.

**Cómo lanzarlo**
- Herramienta `Agent` con `subagent_type: "general-purpose"` y `model: "sonnet"`.
- Pedir que no modifique archivos y que responda corto: compila o no, totales y, por cada fallo,
  el test, lo esperado contra lo obtenido y la causa probable, sin logs.
- Si hay otro trabajo mientras corre, usar `run_in_background: true`.

**Cuándo sí**
- Al terminar un bloque de cambios que compila como unidad: un paso de la spec, o varios seguidos si
  el usuario pidió avanzar sin pausas. Nunca después de cada archivo.
- Con un filtro `-Dtest="..."` limitado a las clases tocadas, más `ArchitectureTest` si hay clases
  nuevas o se movieron dependencias.
- La suite completa (`.\mvnw.cmd -q test`) una sola vez:
  - al cerrar la spec, para verificar los criterios de aceptación;
  - antes de un commit que pida el usuario, si cambió código desde la última corrida verde.
- Después de corregir un fallo: solo las clases que fallaron.

**Cuándo no**
- Si solo cambiaron archivos `.md`, reglas, skills o la spec.
- Si nada cambió desde la última corrida verde de esas mismas clases.
- Una compilación aparte (`mvnw compile`) si después igual se corren tests: `test` ya compila.
- La suite completa y el comando de aceptación en la misma corrida: la suite ya incluye esos tests.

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
