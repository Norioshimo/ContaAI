package xyz.orioportfolio.contaai.modules.users.presentation;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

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
import xyz.orioportfolio.contaai.modules.users.application.command.DisableUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.query.ListUsersQuery;
import xyz.orioportfolio.contaai.modules.users.application.query.UserRef;
import xyz.orioportfolio.contaai.modules.users.application.usecase.CreateUserUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.DisableUserUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.EnableUserUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.GetUserByIdUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.ListUsersUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.ResetUserPasswordUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.UpdateUserUseCase;
import xyz.orioportfolio.contaai.modules.users.presentation.dto.CreateUserRequest;
import xyz.orioportfolio.contaai.modules.users.presentation.dto.ResetPasswordRequest;
import xyz.orioportfolio.contaai.modules.users.presentation.dto.UpdateUserRequest;
import xyz.orioportfolio.contaai.modules.users.presentation.dto.UserResponse;
import xyz.orioportfolio.contaai.shared.response.PageResponse;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.RoleExpressions;
import xyz.orioportfolio.contaai.shared.security.TenantContext;
import xyz.orioportfolio.contaai.shared.util.PageQuery;

/** Usuarios de la empresa propia. Solo el ADMIN; el companyId sale siempre del JWT. */
@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize(RoleExpressions.COMPANY_ADMIN)
@Tag(name = "Usuarios", description = "Gestión de los usuarios de la empresa (ADMIN)")
public class UserController {

	private final ListUsersUseCase listUsers;
	private final CreateUserUseCase createUser;
	private final GetUserByIdUseCase getUserById;
	private final UpdateUserUseCase updateUser;
	private final DisableUserUseCase disableUser;
	private final EnableUserUseCase enableUser;
	private final ResetUserPasswordUseCase resetUserPassword;
	private final TenantContext tenantContext;
	private final CurrentUserProvider currentUserProvider;

	public UserController(ListUsersUseCase listUsers, CreateUserUseCase createUser, GetUserByIdUseCase getUserById,
			UpdateUserUseCase updateUser, DisableUserUseCase disableUser, EnableUserUseCase enableUser,
			ResetUserPasswordUseCase resetUserPassword, TenantContext tenantContext,
			CurrentUserProvider currentUserProvider) {
		this.listUsers = listUsers;
		this.createUser = createUser;
		this.getUserById = getUserById;
		this.updateUser = updateUser;
		this.disableUser = disableUser;
		this.enableUser = enableUser;
		this.resetUserPassword = resetUserPassword;
		this.tenantContext = tenantContext;
		this.currentUserProvider = currentUserProvider;
	}

	@GetMapping
	@Operation(summary = "Listar usuarios con búsqueda por nombre o email y filtros por rol y estado")
	public PageResponse<UserResponse> list(@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size, @RequestParam(required = false) String q,
			@RequestParam(required = false) @Pattern(regexp = "ADMIN|MANAGER|USER") String role,
			@RequestParam(required = false) @Pattern(regexp = "ACTIVE|DISABLED") String status) {
		UUID companyId = tenantContext.requireCompanyId();
		return PageResponse.from(
				listUsers.execute(new ListUsersQuery(companyId, q, role, status, PageQuery.of(page, size))),
				UserResponse::from);
	}

	@PostMapping
	@Operation(summary = "Crear un usuario con contraseña inicial (deberá cambiarla en el primer login)")
	public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
		UUID companyId = tenantContext.requireCompanyId();
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(UserResponse.from(createUser.execute(request.toCommand(companyId))));
	}

	@GetMapping("/{id}")
	@Operation(summary = "Ver un usuario de la empresa")
	public UserResponse get(@PathVariable UUID id) {
		return UserResponse.from(getUserById.execute(new UserRef(tenantContext.requireCompanyId(), id)));
	}

	@PatchMapping("/{id}")
	@Operation(summary = "Editar nombre o rol de un usuario (no el rol propio)")
	public UserResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest request) {
		UUID companyId = tenantContext.requireCompanyId();
		return UserResponse.from(updateUser.execute(request.toCommand(companyId, id, actorId())));
	}

	@PostMapping("/{id}/disable")
	@Operation(summary = "Deshabilitar un usuario y cerrar sus sesiones (no a uno mismo)")
	public UserResponse disable(@PathVariable UUID id) {
		UUID companyId = tenantContext.requireCompanyId();
		return UserResponse.from(disableUser.execute(new DisableUserCommand(companyId, id, actorId())));
	}

	@PostMapping("/{id}/enable")
	@Operation(summary = "Habilitar un usuario")
	public UserResponse enable(@PathVariable UUID id) {
		return UserResponse.from(enableUser.execute(new UserRef(tenantContext.requireCompanyId(), id)));
	}

	@PostMapping("/{id}/reset-password")
	@Operation(summary = "Fijar una contraseña nueva; el usuario deberá cambiarla y se cierran sus sesiones")
	public ResponseEntity<Void> resetPassword(@PathVariable UUID id,
			@Valid @RequestBody ResetPasswordRequest request) {
		resetUserPassword.execute(request.toCommand(tenantContext.requireCompanyId(), id));
		return ResponseEntity.noContent().build();
	}

	private UUID actorId() {
		return currentUserProvider.get().userId();
	}
}
