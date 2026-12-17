package xyz.orioportfolio.contaai.modules.companies.application.usecase;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;
import xyz.orioportfolio.contaai.modules.companies.application.service.AdminCompanyResults;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyNotFoundException;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;

/** Detalle de una empresa para el SUPER_ADMIN, con su cantidad de usuarios. */
@Service
public class GetAdminCompanyUseCase {

	private final CompanyRepository companyRepository;
	private final AdminCompanyResults adminCompanyResults;

	public GetAdminCompanyUseCase(CompanyRepository companyRepository, AdminCompanyResults adminCompanyResults) {
		this.companyRepository = companyRepository;
		this.adminCompanyResults = adminCompanyResults;
	}

	@Transactional(readOnly = true)
	public AdminCompanyResult execute(UUID companyId) {
		return companyRepository.findById(companyId)
				.map(adminCompanyResults::of)
				.orElseThrow(() -> new CompanyNotFoundException(companyId));
	}
}
