---
paths:
  - "backend/**/domain/**"
---

# Backend: capa domain (pura)

Contiene entidades, value objects, reglas de negocio, excepciones de dominio y puertos (interfaces).

## Prohibido
- Anotaciones o imports de `jakarta.persistence`, `org.springframework`, `org.hibernate`, Lombok `@Entity`/`@Data`.
- Importar `application`, `infrastructure` o `presentation`.

## Cómo escribirlo
- Entidad: clase con constructor/fábrica que valida invariantes; sin setters públicos y con métodos con nombre de negocio (`company.deactivate()`).
- Value object: `record` que valida en el constructor compacto (`record Ruc(String value) { Ruc { ... } }`).
- Error de regla: excepción propia que extiende `DomainException` (de `shared/exception`; es Java puro, sin Spring).
- Puerto de salida: interfaz `CompanyRepository` con métodos de negocio (`save`, `findById`, `existsByRuc`), que recibe y devuelve entidades de dominio, nunca JPA.
- Ids: `UUID` generados en el dominio (`UUID.randomUUID()` en la fábrica).

## Ejemplo de estructura
```
companies/domain/
  model/Company.java, model/Ruc.java
  exception/CompanyAlreadyExistsException.java
  port/CompanyRepository.java
```
