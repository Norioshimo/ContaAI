package xyz.orioportfolio.contaai.modules.companies.infrastructure.persistence;

import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;

final class CompanyMapper {

	private CompanyMapper() {
	}

	static Company toDomain(CompanyJpaEntity entity) {
		return Company.restore(entity.getId(), entity.getName(), entity.getLegalName(), entity.getTaxIdentifier(),
				entity.getStatus(), entity.getCreatedAt(), entity.getUpdatedAt());
	}

	static CompanyJpaEntity toJpa(Company company) {
		CompanyJpaEntity entity = new CompanyJpaEntity();
		entity.setId(company.id());
		entity.setName(company.name());
		entity.setLegalName(company.legalName());
		entity.setTaxIdentifier(company.taxIdentifier());
		entity.setStatus(company.status());
		entity.setCreatedAt(company.createdAt());
		entity.setUpdatedAt(company.updatedAt());
		return entity;
	}
}
