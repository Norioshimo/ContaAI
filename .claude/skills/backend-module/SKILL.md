---
name: backend-module
description: Crea un módulo nuevo del backend (p. ej. companies, documents) con sus 4 capas de Clean Architecture (domain, application, infrastructure, presentation) y un primer caso de uso de creación. Usar al pedir "crear módulo", "nuevo módulo" o una entidad nueva del backend.
argument-hint: <modulo> [Entidad] [campos]
---

# Crear módulo del backend

Argumentos: $ARGUMENTS (módulo en plural y minúsculas, entidad en singular PascalCase, campos opcionales).
Si faltan la entidad o los campos, preguntarlos antes de escribir.

Sigue las reglas `.claude/rules/backend-*.md`, que se cargan al editar `backend/`. No las repitas: aplícalas.

## Archivos (base `backend/src/main/java/xyz/orioportfolio/contaai/modules/<modulo>/`)
1. `domain/model/<Entidad>.java`: clase pura con fábrica `create(...)` que valida e id `UUID`, y `restore(...)` para reconstruir desde persistencia.
2. `domain/port/<Entidad>Repository.java`: puerto con `save`, `findById` (`Optional`) y los métodos que pida el negocio.
3. `domain/exception/<Entidad>NotFoundException.java`: extiende `NotFoundException` de shared.
4. `application/command/Create<Entidad>Command.java` + `application/usecase/Create<Entidad>UseCase.java` y `Get<Entidad>ByIdUseCase.java`.
5. `infrastructure/persistence/`: `<Entidad>JpaEntity`, `SpringData<Entidad>Repository`, `<Entidad>Mapper` y `<Entidad>RepositoryAdapter`.
6. `presentation/<Entidad>Controller.java` (`/api/v1/<modulo>`, POST + GET `/{id}`) y `presentation/dto/Create<Entidad>Request.java`, `<Entidad>Response.java`.

## Si aún no existe `shared/`
Crear lo mínimo: `shared/exception/{DomainException,NotFoundException,ConflictException,ForbiddenException,GlobalExceptionHandler}`, según `backend-shared.md`.

## Tests (en `backend/src/test/java/.../modules/<modulo>/`)
- Unitario de `Create<Entidad>UseCase` con el puerto mockeado.
- Unitario de las invariantes de `<Entidad>`.

## Verificar
Al terminar el módulo (no después de cada archivo), `cd backend; .\mvnw.cmd -q test -Dtest="ArchitectureTest,*UseCaseTest,<Entidad>Test"` debe pasar. Correrlo en un subagente `general-purpose` con `model: "sonnet"`, como indica la regla `context-subagents`. Si `ArchitectureTest` falla, corrige la dependencia en lugar de cambiar el test.

Si el usuario también quiere UI, sigue con la skill `frontend-feature`.
