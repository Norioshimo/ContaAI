---
paths:
  - "backend/**/presentation/**"
---

# Backend: capa presentation (API REST)

Recibe HTTP, valida la entrada, llama a un caso de uso y responde con DTO.

## Reglas
- `@RestController @RequestMapping("/api/v1/companies")`: siempre versionado, con el recurso en plural y kebab-case.
- DTO como `record`: `CreateCompanyRequest`, `CompanyResponse`. Son independientes de las entidades JPA y de dominio.
- Validación con Jakarta Validation en el request (`@NotBlank`, `@Size`, `@Email`) y `@Valid @RequestBody` en el controller.
- El controller no tiene lógica: request → command (`request.toCommand()`) → `useCase.execute` → `CompanyResponse.from(result)`.
- Respuestas sin envoltorio: el cuerpo es el DTO (o la lista de DTO); el status lo define `ResponseEntity` (201 al crear, 204 al borrar).
- Sin try/catch: los errores los maneja el `GlobalExceptionHandler` y salen como `ProblemDetail` con `code`.
- Documentar con OpenAPI: `@Tag` en la clase y `@Operation(summary = "...")` por endpoint.
- Prohibido importar `infrastructure` y `jakarta.persistence`.

## Estructura
```
companies/presentation/
  CompanyController.java
  dto/CreateCompanyRequest.java, dto/CompanyResponse.java
```

## Tests
`@WebMvcTest(CompanyController.class)` con el caso de uso mockeado.
