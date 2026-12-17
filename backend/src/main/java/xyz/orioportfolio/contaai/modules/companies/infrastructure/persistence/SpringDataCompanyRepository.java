package xyz.orioportfolio.contaai.modules.companies.infrastructure.persistence;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataCompanyRepository extends JpaRepository<CompanyJpaEntity, UUID> {

	boolean existsByTaxIdentifier(String taxIdentifier);

	/** {@code pattern} ya viene en minúsculas y con los comodines {@code %} puestos. */
	@Query("""
			select c from CompanyJpaEntity c
			where lower(c.name) like :pattern
			   or lower(coalesce(c.legalName, '')) like :pattern
			   or lower(coalesce(c.taxIdentifier, '')) like :pattern
			""")
	Page<CompanyJpaEntity> search(@Param("pattern") String pattern, Pageable pageable);
}
