---
paths:
  - "backend/**/infrastructure/**"
---

# Backend: capa infrastructure

Implementa los puertos del dominio con tecnología concreta: PostgreSQL/JPA, APIs externas, almacenamiento, LLM, etc.

## Persistencia (patrón fijo)
- `CompanyJpaEntity`: `@Entity @Table(name = "companies")`; solo aquí viven las anotaciones JPA. Lombok `@Getter @Setter @NoArgsConstructor` está permitido.
- `SpringDataCompanyRepository extends JpaRepository<CompanyJpaEntity, UUID>`: paquete privado o interno, nunca se expone fuera del módulo.
- `CompanyMapper`: `toDomain(CompanyJpaEntity)` / `toJpa(Company)`, escrito a mano y sin lógica de negocio.
- `CompanyRepositoryAdapter implements CompanyRepository` (puerto de domain), con `@Repository`; usa Spring Data + mapper.

## Reglas
- No importar `presentation`.
- Relaciones con otros módulos: columna `company_id UUID`, sin `@ManyToOne` hacia entidades de otro módulo.
- Clientes externos: interfaz (puerto) en domain y adaptador aquí (`OpenAiChatAdapter`), con la configuración tomada de `.env` vía `@ConfigurationProperties`.

## Estructura
```
companies/infrastructure/persistence/
  CompanyJpaEntity.java, SpringDataCompanyRepository.java,
  CompanyMapper.java, CompanyRepositoryAdapter.java
```

## Tests
`@DataJpaTest` para el adapter.
