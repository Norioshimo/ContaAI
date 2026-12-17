package xyz.orioportfolio.contaai.modules.companies.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;

@Repository
public class CompanyRepositoryAdapter implements CompanyRepository {

	private final SpringDataCompanyRepository springDataRepository;

	CompanyRepositoryAdapter(SpringDataCompanyRepository springDataRepository) {
		this.springDataRepository = springDataRepository;
	}

	@Override
	public Company save(Company company) {
		return CompanyMapper.toDomain(springDataRepository.save(CompanyMapper.toJpa(company)));
	}

	@Override
	public Optional<Company> findById(UUID id) {
		return springDataRepository.findById(id).map(CompanyMapper::toDomain);
	}
}
