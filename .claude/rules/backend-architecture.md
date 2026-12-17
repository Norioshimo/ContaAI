---
paths:
  - "backend/**"
---

# Backend: Clean Architecture en un monolito modular

Paquete base: `xyz.orioportfolio.contaai`

```
shared/{config,security,exception,response,util,constants}
modules/<modulo>/{domain,application,infrastructure,presentation}
```

Módulos previstos: `auth`, `users`, `companies`, `documents`, `chat`.

## Regla de dependencias (la hace cumplir `ArchitectureTest`)
- presentation → application → domain
- infrastructure → domain (implementa sus puertos)
- domain no depende de nada: ni Spring, ni JPA, ni otras capas.
- shared no depende de modules.

## Entre módulos
- Un módulo usa otro solo a través de los casos de uso (`application`) de ese otro módulo.
- Nunca se importa `infrastructure` ni las entidades JPA de otro módulo.
- Las relaciones entre agregados de módulos distintos se guardan por id (`UUID companyId`), no por referencia JPA.

## Configuración
- `application.properties` + `.env` de la raíz. No usar `application.yml`.
- Esquema: `spring.jpa.hibernate.ddl-auto` según `DB_DDL_AUTO`. Si se agrega Liquibase, los changelogs irán en `src/main/resources/db/changelog/`.

Detalle por capa: `backend-domain.md`, `backend-application.md`, `backend-infrastructure.md`, `backend-presentation.md` y `backend-shared.md`.
