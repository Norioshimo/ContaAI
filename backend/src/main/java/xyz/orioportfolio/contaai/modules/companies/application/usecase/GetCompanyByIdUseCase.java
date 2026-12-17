package xyz.orioportfolio.contaai.modules.companies.application.usecase;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.companies.application.result.CompanyResult;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyNotFoundException;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;

@Service
public class GetCompanyByIdUseCase {

	private final CompanyRepository companyRepository;

	public GetCompanyByIdUseCase(CompanyRepository companyRepository) {
		this.companyRepository = companyRepository;
	}

	@Transactional(readOnly = true)
	public CompanyResult execute(UUID companyId) {
		return companyRepository.findById(companyId)
				.map(CompanyResult::from)
				.orElseThrow(() -> new CompanyNotFoundException(companyId));
	}
}
