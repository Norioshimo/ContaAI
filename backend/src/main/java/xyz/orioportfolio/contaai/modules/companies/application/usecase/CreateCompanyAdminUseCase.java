package xyz.orioportfolio.contaai.modules.companies.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.companies.application.command.CreateCompanyAdminCommand;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyNotFoundException;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;
import xyz.orioportfolio.contaai.modules.users.application.command.CreateUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.application.usecase.CreateUserUseCase;

/** El SUPER_ADMIN agrega un ADMIN a una empresa (p. ej. si el único ADMIN perdió el acceso). */
@Service
public class CreateCompanyAdminUseCase {

	private final CompanyRepository companyRepository;
	private final CreateUserUseCase createUser;

	public CreateCompanyAdminUseCase(CompanyRepository companyRepository, CreateUserUseCase createUser) {
		this.companyRepository = companyRepository;
		this.createUser = createUser;
	}

	@Transactional
	public UserResult execute(CreateCompanyAdminCommand command) {
		if (companyRepository.findById(command.companyId()).isEmpty()) {
			throw new CompanyNotFoundException(command.companyId());
		}
		return createUser.execute(new CreateUserCommand(command.companyId(), command.name(), command.email(),
				CreateCompanyUseCase.ADMIN_ROLE, command.initialPassword()));
	}
}
