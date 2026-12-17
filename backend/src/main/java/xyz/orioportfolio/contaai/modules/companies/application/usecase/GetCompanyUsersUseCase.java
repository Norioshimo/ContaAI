package xyz.orioportfolio.contaai.modules.companies.application.usecase;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyNotFoundException;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.application.usecase.ListCompanyUsersUseCase;

/** Usuarios de una empresa vistos por el SUPER_ADMIN; 404 si la empresa no existe. */
@Service
public class GetCompanyUsersUseCase {

	private final CompanyRepository companyRepository;
	private final ListCompanyUsersUseCase listCompanyUsers;

	public GetCompanyUsersUseCase(CompanyRepository companyRepository, ListCompanyUsersUseCase listCompanyUsers) {
		this.companyRepository = companyRepository;
		this.listCompanyUsers = listCompanyUsers;
	}

	@Transactional(readOnly = true)
	public List<UserResult> execute(UUID companyId) {
		if (companyRepository.findById(companyId).isEmpty()) {
			throw new CompanyNotFoundException(companyId);
		}
		return listCompanyUsers.execute(companyId);
	}
}
