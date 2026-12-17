---
name: backend-use-case
description: Añade un caso de uso y su endpoint REST a un módulo existente del backend (p. ej. actualizar empresa, listar documentos, desactivar usuario). Usar al pedir un endpoint, una operación o un caso de uso nuevo en el backend.
argument-hint: <modulo> <Accion> (p. ej. companies UpdateCompany)
---

# Añadir caso de uso + endpoint

Argumentos: $ARGUMENTS. Si el módulo no existe, usa antes la skill `backend-module`.

Lee primero lo que ya existe en `modules/<modulo>/` y sigue su estilo. Las reglas `backend-*.md` aplican.

## Pasos (de adentro hacia afuera)
1. **Domain**: si la operación cambia el estado, añade un método de negocio a la entidad (`company.rename(name)`) con sus validaciones. Si necesita una consulta nueva, añade el método al puerto.
2. **Infrastructure**: implementa el método nuevo del puerto en el adapter (y en `SpringData*Repository` si hace falta) y actualiza el mapper si hay campos nuevos.
3. **Application**: `<Accion>UseCase` con `execute(<Accion>Command)`; añade `@Transactional` si escribe.
4. **Presentation**: DTO request con Jakarta Validation, response `record`, método en el controller existente y `@Operation`.

## Convención HTTP
- Crear: POST `/api/v1/<modulo>` → 201
- Leer: GET `/{id}` → 200
- Listar: GET con `page` y `size` → 200
- Reemplazar o editar: PUT/PATCH `/{id}` → 200
- Borrar: DELETE `/{id}` → 204
- Acción de negocio: POST `/{id}/<accion>` (p. ej. `/{id}/deactivate`)

## Tests
- Unitario del caso de uso.
- `@WebMvcTest` del endpoint nuevo (validación 400 + caso feliz).
- Ejecutar una vez, al terminar el caso de uso y su endpoint, con `.\mvnw.cmd -q test -Dtest="ArchitectureTest,<Accion>*"`. Correrlo en un subagente `general-purpose` con `model: "sonnet"`, como indica la regla `context-subagents`.

Al terminar, indica el método y la ruta del endpoint y el formato del request/response, para usarlos en el frontend.
