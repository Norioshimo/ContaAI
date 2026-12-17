package xyz.orioportfolio.contaai.modules.companies.application.usecase;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.companies.application.command.CreateCompanyCommand;
import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyTaxIdAlreadyExistsException;
import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;
import xyz.orioportfolio.contaai.modules.users.application.command.CreateUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.usecase.CreateUserUseCase;

/**
 * Crea una empresa y su primer ADMIN en la misma transacción: si falla el alta del ADMIN (p. ej. email
 * repetido), la empresa tampoco queda creada.
 */
@Service
public class CreateCompanyUseCase {

	static final String ADMIN_ROLE = "ADMIN";

	private final CompanyRepository companyRepository;
	private final CreateUserUseCase createUser;
	private final Clock clock;

	public CreateCompanyUseCase(CompanyRepository companyRepository, CreateUserUseCase createUser, Clock clock) {
		this.companyRepository = companyRepository;
		this.createUser = createUser;
		this.clock = clock;
	}

	@Transactional
	public AdminCompanyResult execute(CreateCompanyCommand command) {
		String taxIdentifier = Company.normalizeTaxIdentifier(command.taxIdentifier());
		if (taxIdentifier != null && companyRepository.existsByTaxIdentifier(taxIdentifier)) {
			throw new CompanyTaxIdAlreadyExistsException(taxIdentifier);
		}
		Company company = companyRepository.save(
				Company.create(command.name(), command.legalName(), taxIdentifier, clock.instant()));
		createUser.execute(new CreateUserCommand(company.id(), command.adminName(), command.adminEmail(), ADMIN_ROLE,
				command.adminInitialPassword()));
		return AdminCompanyResult.from(company, 1);
	}
}
