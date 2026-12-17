package xyz.orioportfolio.contaai.modules.companies.application.usecase;

import java.time.Clock;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.auth.application.usecase.RevokeCompanySessionsUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;
import xyz.orioportfolio.contaai.modules.companies.application.service.AdminCompanyResults;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyNotFoundException;
import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;

/** Suspende una empresa y cierra las sesiones de todos sus usuarios (ya no pueden hacer login ni refresh). */
@Service
public class SuspendCompanyUseCase {

	private final CompanyRepository companyRepository;
	private final RevokeCompanySessionsUseCase revokeCompanySessions;
	private final AdminCompanyResults adminCompanyResults;
	private final Clock clock;

	public SuspendCompanyUseCase(CompanyRepository companyRepository,
			RevokeCompanySessionsUseCase revokeCompanySessions, AdminCompanyResults adminCompanyResults,
			Clock clock) {
		this.companyRepository = companyRepository;
		this.revokeCompanySessions = revokeCompanySessions;
		this.adminCompanyResults = adminCompanyResults;
		this.clock = clock;
	}

	@Transactional
	public AdminCompanyResult execute(UUID companyId) {
		Company company = companyRepository.findById(companyId)
				.orElseThrow(() -> new CompanyNotFoundException(companyId));
		company.suspend(clock.instant());
		Company saved = companyRepository.save(company);
		revokeCompanySessions.execute(companyId);
		return adminCompanyResults.of(saved);
	}
}
