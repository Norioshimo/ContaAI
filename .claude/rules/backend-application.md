---
paths:
  - "backend/**/application/**"
---

# Backend: capa application (casos de uso)

Orquesta el dominio: carga, invoca reglas, persiste mediante puertos y publica eventos.

## Reglas
- Una clase por caso de uso: `CreateCompanyUseCase`, `GetCompanyByIdUseCase`, con un único método público `execute(...)`.
- Entrada: `record` Command/Query propio (`CreateCompanyCommand`), no el DTO HTTP.
- Salida: entidad de dominio o `record` Result propio; nunca entidades JPA ni `ResponseEntity`.
- Depende solo de `domain` (entidades y puertos) y de casos de uso de otros módulos.
- Se permiten `@Service` y `@Transactional` (org.springframework.transaction); están prohibidos `org.springframework.web`, `org.springframework.data` y `jakarta.persistence`.
- Sin reglas de negocio aquí: si es un "if" del negocio, va en la entidad.
- Si algo no existe, lanzar una excepción de dominio (`CompanyNotFoundException`) y no devolver `null`.

## Estructura
```
companies/application/
  command/CreateCompanyCommand.java
  usecase/CreateCompanyUseCase.java
```

## Tests
Pruebas unitarias con un fake o Mockito del puerto, sin levantar Spring.
