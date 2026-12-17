package xyz.orioportfolio.contaai.modules.companies.application.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;
import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;
import xyz.orioportfolio.contaai.modules.users.application.usecase.CountUsersByCompanyUseCase;
import xyz.orioportfolio.contaai.shared.util.PageResult;

/** Arma los {@link AdminCompanyResult} con la cantidad de usuarios, en una sola consulta por página. */
@Service
public class AdminCompanyResults {

	private final CountUsersByCompanyUseCase countUsersByCompany;

	public AdminCompanyResults(CountUsersByCompanyUseCase countUsersByCompany) {
		this.countUsersByCompany = countUsersByCompany;
	}

	public AdminCompanyResult of(Company company) {
		long userCount = countUsersByCompany.execute(List.of(company.id())).getOrDefault(company.id(), 0L);
		return AdminCompanyResult.from(company, userCount);
	}

	public PageResult<AdminCompanyResult> of(PageResult<Company> page) {
		List<UUID> ids = page.content().stream().map(Company::id).toList();
		Map<UUID, Long> counts = countUsersByCompany.execute(ids);
		return page.map(company -> AdminCompanyResult.from(company, counts.getOrDefault(company.id(), 0L)));
	}
}
