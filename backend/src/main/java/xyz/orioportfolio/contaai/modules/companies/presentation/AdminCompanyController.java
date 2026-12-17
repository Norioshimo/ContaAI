package xyz.orioportfolio.contaai.modules.companies.presentation;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import xyz.orioportfolio.contaai.modules.companies.application.query.ListCompaniesQuery;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.ActivateCompanyUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.CreateCompanyAdminUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.CreateCompanyUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.GetAdminCompanyUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.GetCompanyUsersUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.ListCompaniesUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.SuspendCompanyUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.UpdateCompanyUseCase;
import xyz.orioportfolio.contaai.modules.companies.presentation.dto.AdminCompanyResponse;
import xyz.orioportfolio.contaai.modules.companies.presentation.dto.CompanyAdminResponse;
import xyz.orioportfolio.contaai.modules.companies.presentation.dto.CreateAdminRequest;
import xyz.orioportfolio.contaai.modules.companies.presentation.dto.CreateCompanyRequest;
import xyz.orioportfolio.contaai.modules.companies.presentation.dto.UpdateCompanyRequest;
import xyz.orioportfolio.contaai.modules.companies.presentation.dto.UserSummaryResponse;
import xyz.orioportfolio.contaai.shared.response.PageResponse;
import xyz.orioportfolio.contaai.shared.security.RoleExpressions;
import xyz.orioportfolio.contaai.shared.util.PageQuery;

/** Administración de empresas de la plataforma. Solo el SUPER_ADMIN. */
@RestController
@RequestMapping("/api/v1/admin/companies")
@PreAuthorize(RoleExpressions.SUPER_ADMIN)
@Tag(name = "Administración de empresas", description = "Alta, edición, suspensión y ADMIN de las empresas (SUPER_ADMIN)")
public class AdminCompanyController {

	private final ListCompaniesUseCase listCompanies;
	private final CreateCompanyUseCase createCompany;
	private final GetAdminCompanyUseCase getAdminCompany;
	private final UpdateCompanyUseCase updateCompany;
	private final SuspendCompanyUseCase suspendCompany;
	private final ActivateCompanyUseCase activateCompany;
	private final GetCompanyUsersUseCase getCompanyUsers;
	private final CreateCompanyAdminUseCase createCompanyAdmin;

	public AdminCompanyController(ListCompaniesUseCase listCompanies, CreateCompanyUseCase createCompany,
			GetAdminCompanyUseCase getAdminCompany, UpdateCompanyUseCase updateCompany,
			SuspendCompanyUseCase suspendCompany, ActivateCompanyUseCase activateCompany,
			GetCompanyUsersUseCase getCompanyUsers, CreateCompanyAdminUseCase createCompanyAdmin) {
		this.listCompanies = listCompanies;
		this.createCompany = createCompany;
		this.getAdminCompany = getAdminCompany;
		this.updateCompany = updateCompany;
		this.suspendCompany = suspendCompany;
		this.activateCompany = activateCompany;
		this.getCompanyUsers = getCompanyUsers;
		this.createCompanyAdmin = createCompanyAdmin;
	}

	@GetMapping
	@Operation(summary = "Listar empresas con búsqueda por nombre, razón social o identificador fiscal")
	public PageResponse<AdminCompanyResponse> list(@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size, @RequestParam(required = false) String q) {
		return PageResponse.from(listCompanies.execute(new ListCompaniesQuery(q, PageQuery.of(page, size))),
				AdminCompanyResponse::from);
	}

	@PostMapping
	@Operation(summary = "Crear una empresa junto con su primer ADMIN")
	public ResponseEntity<AdminCompanyResponse> create(@Valid @RequestBody CreateCompanyRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(AdminCompanyResponse.from(createCompany.execute(request.toCommand())));
	}

	@GetMapping("/{id}")
	@Operation(summary = "Ver el detalle de una empresa")
	public AdminCompanyResponse get(@PathVariable UUID id) {
		return AdminCompanyResponse.from(getAdminCompany.execute(id));
	}

	@PatchMapping("/{id}")
	@Operation(summary = "Editar nombre, razón social o identificador fiscal de una empresa")
	public AdminCompanyResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateCompanyRequest request) {
		return AdminCompanyResponse.from(updateCompany.execute(request.toCommand(id)));
	}

	@PostMapping("/{id}/suspend")
	@Operation(summary = "Suspender una empresa y cerrar las sesiones de sus usuarios")
	public AdminCompanyResponse suspend(@PathVariable UUID id) {
		return AdminCompanyResponse.from(suspendCompany.execute(id));
	}

	@PostMapping("/{id}/activate")
	@Operation(summary = "Reactivar una empresa suspendida")
	public AdminCompanyResponse activate(@PathVariable UUID id) {
		return AdminCompanyResponse.from(activateCompany.execute(id));
	}

	@GetMapping("/{id}/users")
	@Operation(summary = "Listar los usuarios de una empresa")
	public List<UserSummaryResponse> users(@PathVariable UUID id) {
		return getCompanyUsers.execute(id).stream().map(UserSummaryResponse::from).toList();
	}

	@PostMapping("/{id}/admins")
	@Operation(summary = "Agregar un ADMIN a una empresa")
	public ResponseEntity<CompanyAdminResponse> createAdmin(@PathVariable UUID id,
			@Valid @RequestBody CreateAdminRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(CompanyAdminResponse.from(createCompanyAdmin.execute(request.toCommand(id))));
	}
}
