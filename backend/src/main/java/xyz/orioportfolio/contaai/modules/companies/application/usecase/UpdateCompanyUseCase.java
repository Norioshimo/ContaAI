package xyz.orioportfolio.contaai.modules.companies.application.usecase;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.companies.application.command.UpdateCompanyCommand;
import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;
import xyz.orioportfolio.contaai.modules.companies.application.service.AdminCompanyResults;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyNotFoundException;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyTaxIdAlreadyExistsException;
import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;

/**
 * Edita los datos de una empresa. Lo usan el SUPER_ADMIN (cualquier empresa) y el ADMIN (la suya, sin
 * {@code taxIdentifier}: el controller no lo acepta).
 */
@Service
public class UpdateCompanyUseCase {

	private final CompanyRepository companyRepository;
	private final AdminCompanyResults adminCompanyResults;
	private final Clock clock;

	public UpdateCompanyUseCase(CompanyRepository companyRepository, AdminCompanyResults adminCompanyResults,
			Clock clock) {
		this.companyRepository = companyRepository;
		this.adminCompanyResults = adminCompanyResults;
		this.clock = clock;
	}

	@Transactional
	public AdminCompanyResult execute(UpdateCompanyCommand command) {
		Company company = companyRepository.findById(command.companyId())
				.orElseThrow(() -> new CompanyNotFoundException(command.companyId()));
		Instant now = clock.instant();
		if (command.name() != null) {
			company.rename(command.name(), now);
		}
		if (command.legalName() != null || command.taxIdentifier() != null) {
			String legalName = command.legalName() != null ? command.legalName() : company.legalName();
			String taxIdentifier = command.taxIdentifier() != null
					? Company.normalizeTaxIdentifier(command.taxIdentifier())
					: company.taxIdentifier();
			boolean taxIdChanged = taxIdentifier != null && !taxIdentifier.equals(company.taxIdentifier());
			if (taxIdChanged && companyRepository.existsByTaxIdentifier(taxIdentifier)) {
				throw new CompanyTaxIdAlreadyExistsException(taxIdentifier);
			}
			company.updateLegalData(legalName, taxIdentifier, now);
		}
		return adminCompanyResults.of(companyRepository.save(company));
	}
}
