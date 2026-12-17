package xyz.orioportfolio.contaai.modules.companies.presentation;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.GetCompanyByIdUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.UpdateCompanyUseCase;
import xyz.orioportfolio.contaai.modules.companies.presentation.dto.CompanyResponse;
import xyz.orioportfolio.contaai.modules.companies.presentation.dto.UpdateOwnCompanyRequest;
import xyz.orioportfolio.contaai.shared.security.RoleExpressions;
import xyz.orioportfolio.contaai.shared.security.TenantContext;

/** La empresa del usuario autenticado; el id sale siempre del JWT. */
@RestController
@RequestMapping("/api/v1/companies")
@Tag(name = "Empresa", description = "Datos de la empresa propia")
public class CompanyController {

	private final GetCompanyByIdUseCase getCompanyById;
	private final UpdateCompanyUseCase updateCompany;
	private final TenantContext tenantContext;

	public CompanyController(GetCompanyByIdUseCase getCompanyById, UpdateCompanyUseCase updateCompany,
			TenantContext tenantContext) {
		this.getCompanyById = getCompanyById;
		this.updateCompany = updateCompany;
		this.tenantContext = tenantContext;
	}

	@GetMapping("/me")
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Ver los datos de la empresa propia")
	public CompanyResponse me() {
		return CompanyResponse.from(getCompanyById.execute(tenantContext.requireCompanyId()));
	}

	@PatchMapping("/me")
	@PreAuthorize(RoleExpressions.COMPANY_ADMIN)
	@Operation(summary = "Editar nombre o razón social de la empresa propia (ADMIN)")
	public CompanyResponse updateMe(@Valid @RequestBody UpdateOwnCompanyRequest request) {
		return CompanyResponse.from(updateCompany.execute(request.toCommand(tenantContext.requireCompanyId())));
	}
}
