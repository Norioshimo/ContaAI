---
name: fullstack-endpoint
description: Implementa una funcionalidad completa de punta a punta, del caso de uso y el endpoint en Spring Boot al service, el hook y la UI en React. Usar cuando se pide algo que necesita backend y frontend a la vez (p. ej. "registrar empresa desde la UI").
argument-hint: <modulo> <Accion> [descripción]
disable-model-invocation: true
---

# Funcionalidad completa (backend + frontend)

Argumentos: $ARGUMENTS

1. **Contrato primero**: define y muestra en 5–10 líneas el método, la ruta `/api/v1/...`, los campos del request con sus validaciones, el response y los códigos de error. Confírmalo con el usuario si hay ambigüedad.
2. **Backend**: si el módulo no existe, sigue la skill `backend-module`; si existe, sigue `backend-use-case`. Al terminar, los tests deben pasar.
3. **Frontend**: sigue la skill `frontend-feature` usando el mismo contrato. Las validaciones de Zod deben coincidir con las de Jakarta.
4. **Errores**: el formulario muestra `errors` del `ProblemDetail` por campo y `detail` como error general; la lógica se decide por `code`.
5. **Verificar** una sola vez, al final: backend con `.\mvnw.cmd -q test -Dtest="ArchitectureTest,<Accion>*"` y frontend con `bun run build; bun run lint`. Correr las dos verificaciones en paralelo, cada una en un subagente `general-purpose` con `model: "sonnet"`, como indica la regla `context-subagents`.

Resumen final: endpoint, archivos creados por capa y cómo probarlo (Swagger en `http://localhost:8080/swagger-ui.html`).
