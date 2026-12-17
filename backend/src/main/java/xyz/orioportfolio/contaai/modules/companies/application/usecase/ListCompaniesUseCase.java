package xyz.orioportfolio.contaai.modules.companies.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.companies.application.query.ListCompaniesQuery;
import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;
import xyz.orioportfolio.contaai.modules.companies.application.service.AdminCompanyResults;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;
import xyz.orioportfolio.contaai.shared.util.PageResult;

/** Página de empresas para el SUPER_ADMIN, con la cantidad de usuarios de cada una. */
@Service
public class ListCompaniesUseCase {

	private final CompanyRepository companyRepository;
	private final AdminCompanyResults adminCompanyResults;

	public ListCompaniesUseCase(CompanyRepository companyRepository, AdminCompanyResults adminCompanyResults) {
		this.companyRepository = companyRepository;
		this.adminCompanyResults = adminCompanyResults;
	}

	@Transactional(readOnly = true)
	public PageResult<AdminCompanyResult> execute(ListCompaniesQuery query) {
		return adminCompanyResults.of(companyRepository.search(query.q(), query.page()));
	}
}
