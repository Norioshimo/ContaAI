---
paths:
  - "backend/**/shared/**"
  - "backend/**/presentation/**"
---

# Backend: shared (transversal)

Solo contiene código técnico reutilizable por todos los módulos. Nunca contiene lógica ni tipos de un módulo concreto.

- `config/`: beans globales (CORS, OpenAPI `@Bean OpenAPI`, Jackson).
- `security/`: filtros, JWT y `SecurityConfig` (con `@EnableMethodSecurity`; los casos de uso de login viven en `modules/auth`).
  - `TenantContext.requireCompanyId()`: única fuente del `companyId` del usuario (sale del JWT). La llaman solo los controllers, que pasan el `companyId` en el `Command`/`Query`; los casos de uso nunca leen el contexto de seguridad. Si el usuario es `SUPER_ADMIN`, lanza `TenantRequiredException`.
- `exception/`: `DomainException(String code, String message)` y sus subclases `NotFoundException`, `ConflictException`, `ForbiddenException` (y su subclase `TenantRequiredException`, `code: TENANT_REQUIRED`) `UnauthorizedException` y `ServiceUnavailableException` (falla un servicio externo; todas Java puro, porque las usa el dominio) y `GlobalExceptionHandler` (`@RestControllerAdvice` que extiende `ResponseEntityExceptionHandler`).
- `util/` y `constants/`: helpers sin estado.
  - `util/PageQuery(int page, int size)` y `util/PageResult<T>(content, page, size, totalElements, totalPages)`: paginación en Java puro para los puertos del dominio y los casos de uso (la capa `application` no usa `org.springframework.data.Page`). `PageQuery.of(page, size)` normaliza los parámetros de la petición (default 20, máximo 100).
- `response/PageResponse<T>`: formato de página de la API (`{ content, page, size, totalElements, totalPages }`). Los controllers lo arman con `PageResponse.from(pageResult, Response::from)`.

## Manejo centralizado de errores
Todo error sale como `ProblemDetail` (RFC 9457, `application/problem+json`) con la propiedad `code` estable:

- `MethodArgumentNotValidException` → 400, `code: VALIDATION_ERROR` y `errors: { campo: mensaje }`.
- `UnauthorizedException` → 401, `NotFoundException` → 404, `ConflictException` → 409, `ForbiddenException` → 403, `ServiceUnavailableException` → 503, otra `DomainException` → 422; el `code` es el de la excepción (`COMPANY_ALREADY_EXISTS`).
- `AccessDeniedException` (rechazo de `@PreAuthorize`) → 403, `code: FORBIDDEN`.
- Errores propios de Spring MVC → su status, con `code` igual al nombre del status (`NOT_FOUND`).
- `Exception` → 500, `code: INTERNAL_ERROR`, sin exponer el stack trace.

Las respuestas de éxito no llevan envoltorio: devuelven el DTO directo.
