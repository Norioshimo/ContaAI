package xyz.orioportfolio.contaai.modules.companies.application.usecase;

import java.time.Clock;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;
import xyz.orioportfolio.contaai.modules.companies.application.service.AdminCompanyResults;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyNotFoundException;
import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;

/** Reactiva una empresa suspendida: sus usuarios vuelven a poder iniciar sesión. */
@Service
public class ActivateCompanyUseCase {

	private final CompanyRepository companyRepository;
	private final AdminCompanyResults adminCompanyResults;
	private final Clock clock;

	public ActivateCompanyUseCase(CompanyRepository companyRepository, AdminCompanyResults adminCompanyResults,
			Clock clock) {
		this.companyRepository = companyRepository;
		this.adminCompanyResults = adminCompanyResults;
		this.clock = clock;
	}

	@Transactional
	public AdminCompanyResult execute(UUID companyId) {
		Company company = companyRepository.findById(companyId)
				.orElseThrow(() -> new CompanyNotFoundException(companyId));
		company.activate(clock.instant());
		return adminCompanyResults.of(companyRepository.save(company));
	}
}
