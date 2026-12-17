---
paths:
  - "backend/**/shared/**"
  - "backend/**/presentation/**"
---

# Backend: shared (transversal)

Solo contiene código técnico reutilizable por todos los módulos. Nunca contiene lógica ni tipos de un módulo concreto.

- `config/`: beans globales (CORS, OpenAPI `@Bean OpenAPI`, Jackson).
- `security/`: filtros, JWT y `SecurityConfig` (los casos de uso de login viven en `modules/auth`).
- `exception/`: `DomainException` y `NotFoundException extends DomainException` (las dos son Java puro, porque las usa el dominio) y `GlobalExceptionHandler` (`@RestControllerAdvice`).
- `response/`: `ApiResponse<T>(boolean success, T data, ApiError error)` y `ApiError(String code, String message, List<FieldError> fields)`.
- `util/` y `constants/`: helpers sin estado.

## Manejo centralizado de errores
- `MethodArgumentNotValidException` → 400 con `fields`.
- `NotFoundException` → 404.
- `DomainException` → 409 o 422 con un `code` estable (`COMPANY_ALREADY_EXISTS`).
- `Exception` → 500 sin exponer el stack trace.

Todas las respuestas, de éxito o de error, usan `ApiResponse` para que el frontend tenga un solo formato.
