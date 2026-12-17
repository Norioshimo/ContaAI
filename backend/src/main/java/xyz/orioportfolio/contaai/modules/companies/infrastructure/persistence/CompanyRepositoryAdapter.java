package xyz.orioportfolio.contaai.modules.companies.infrastructure.persistence;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@Repository
public class CompanyRepositoryAdapter implements CompanyRepository {

	private static final Sort BY_NAME = Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"));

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

	@Override
	public boolean existsByTaxIdentifier(String taxIdentifier) {
		return springDataRepository.existsByTaxIdentifier(taxIdentifier);
	}

	@Override
	public PageResult<Company> search(String q, PageQuery query) {
		PageRequest pageable = PageRequest.of(query.page(), query.size(), BY_NAME);
		Page<CompanyJpaEntity> page = q == null || q.isBlank()
				? springDataRepository.findAll(pageable)
				: springDataRepository.search(LikePattern.contains(q), pageable);
		return PageResult.of(page.getContent().stream().map(CompanyMapper::toDomain).toList(), query,
				page.getTotalElements());
	}

	/** Patrón {@code like} en minúsculas que busca el texto en cualquier posición. */
	static final class LikePattern {

		private LikePattern() {
		}

		static String contains(String q) {
			return "%" + q.strip().toLowerCase(Locale.ROOT) + "%";
		}
	}
}
