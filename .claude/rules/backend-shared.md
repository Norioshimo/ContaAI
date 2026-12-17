---
paths:
  - "backend/**/shared/**"
  - "backend/**/presentation/**"
---

# Backend: shared (transversal)

Solo contiene código técnico reutilizable por todos los módulos. Nunca contiene lógica ni tipos de un módulo concreto.

- `config/`: beans globales (CORS, OpenAPI `@Bean OpenAPI`, Jackson).
- `security/`: filtros, JWT y `SecurityConfig` (los casos de uso de login viven en `modules/auth`).
- `exception/`: `DomainException(String code, String message)` y sus subclases `NotFoundException`, `ConflictException`, `ForbiddenException` y `UnauthorizedException` (todas Java puro, porque las usa el dominio) y `GlobalExceptionHandler` (`@RestControllerAdvice` que extiende `ResponseEntityExceptionHandler`).
- `util/` y `constants/`: helpers sin estado.

## Manejo centralizado de errores
Todo error sale como `ProblemDetail` (RFC 9457, `application/problem+json`) con la propiedad `code` estable:

- `MethodArgumentNotValidException` → 400, `code: VALIDATION_ERROR` y `errors: { campo: mensaje }`.
- `UnauthorizedException` → 401, `NotFoundException` → 404, `ConflictException` → 409, `ForbiddenException` → 403, otra `DomainException` → 422; el `code` es el de la excepción (`COMPANY_ALREADY_EXISTS`).
- Errores propios de Spring MVC → su status, con `code` igual al nombre del status (`NOT_FOUND`).
- `Exception` → 500, `code: INTERNAL_ERROR`, sin exponer el stack trace.

Las respuestas de éxito no llevan envoltorio: devuelven el DTO directo.
