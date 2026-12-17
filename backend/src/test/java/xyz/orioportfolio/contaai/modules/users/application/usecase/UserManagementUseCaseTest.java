package xyz.orioportfolio.contaai.modules.users.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.auth.application.usecase.RevokeUserSessionsUseCase;
import xyz.orioportfolio.contaai.modules.users.UserFixtures;
import xyz.orioportfolio.contaai.modules.users.UserFixtures.FakePasswordHasher;
import xyz.orioportfolio.contaai.modules.users.application.command.DisableUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.command.ResetUserPasswordCommand;
import xyz.orioportfolio.contaai.modules.users.application.command.UpdateUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.query.ListUsersQuery;
import xyz.orioportfolio.contaai.modules.users.application.query.UserRef;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.domain.exception.SelfModificationNotAllowedException;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserNotFoundException;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserRole;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserStatus;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserSearchFilter;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

/** Casos de uso de gestión de usuarios de una empresa, con el puerto mockeado. */
class UserManagementUseCaseTest {

	private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");

	private UserRepository userRepository;
	private RevokeUserSessionsUseCase revokeUserSessions;
	private Clock clock;
	private User user;
	private UUID companyId;
	private final UUID actorId = UUID.randomUUID();

	@BeforeEach
	void setUp() {
		userRepository = mock(UserRepository.class);
		revokeUserSessions = mock(RevokeUserSessionsUseCase.class);
		clock = Clock.fixed(NOW, ZoneOffset.UTC);
		user = UserFixtures.admin("vieja123", UserStatus.ACTIVE);
		companyId = user.companyId();
		when(userRepository.findByIdAndCompanyId(user.id(), companyId)).thenReturn(Optional.of(user));
		when(userRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
	}

	@Test
	void getUserById_deSuEmpresa() {
		UserResult result = new GetUserByIdUseCase(userRepository).execute(new UserRef(companyId, user.id()));

		assertThat(result.id()).isEqualTo(user.id());
	}

	@Test
	void getUserById_deOtraEmpresa_esNoEncontrado() {
		GetUserByIdUseCase useCase = new GetUserByIdUseCase(userRepository);

		assertThatThrownBy(() -> useCase.execute(new UserRef(UUID.randomUUID(), user.id())))
				.isInstanceOf(UserNotFoundException.class)
				.extracting("code").isEqualTo("USER_NOT_FOUND");
	}

	@Test
	void listUsers_convierteLosFiltrosYFiltraPorEmpresa() {
		PageQuery page = new PageQuery(0, 20);
		UserSearchFilter filter = new UserSearchFilter("ana", UserRole.ADMIN, UserStatus.ACTIVE);
		when(userRepository.search(companyId, filter, page)).thenReturn(PageResult.of(List.of(user), page, 1));

		PageResult<UserResult> result = new ListUsersUseCase(userRepository)
				.execute(new ListUsersQuery(companyId, "ana", "ADMIN", "ACTIVE", page));

		assertThat(result.content()).extracting(UserResult::id).containsExactly(user.id());
		assertThat(result.totalElements()).isEqualTo(1);
	}

	@Test
	void updateUser_cambiaNombreYRol() {
		UserResult result = new UpdateUserUseCase(userRepository, clock)
				.execute(new UpdateUserCommand(companyId, user.id(), actorId, "Ana María", "MANAGER"));

		assertThat(result.name()).isEqualTo("Ana María");
		assertThat(result.role()).isEqualTo("MANAGER");
	}

	@Test
	void updateUser_soloNombre_noTocaElRol() {
		UserResult result = new UpdateUserUseCase(userRepository, clock)
				.execute(new UpdateUserCommand(companyId, user.id(), actorId, "Ana María", null));

		assertThat(result.role()).isEqualTo("ADMIN");
	}

	@Test
	void updateUser_propioRol_falla409() {
		UpdateUserUseCase useCase = new UpdateUserUseCase(userRepository, clock);

		assertThatThrownBy(() -> useCase.execute(new UpdateUserCommand(companyId, user.id(), user.id(), null, "USER")))
				.isInstanceOf(SelfModificationNotAllowedException.class);
		verify(userRepository, never()).save(any());
	}

	@Test
	void updateUser_deOtraEmpresa_esNoEncontrado() {
		UpdateUserUseCase useCase = new UpdateUserUseCase(userRepository, clock);

		assertThatThrownBy(() -> useCase.execute(
				new UpdateUserCommand(UUID.randomUUID(), user.id(), actorId, "X", null)))
				.isInstanceOf(UserNotFoundException.class);
		verify(userRepository, never()).save(any());
	}

	@Test
	void disableUser_deshabilitaYRevocaSesiones() {
		UserResult result = new DisableUserUseCase(userRepository, revokeUserSessions, clock)
				.execute(new DisableUserCommand(companyId, user.id(), actorId));

		assertThat(result.status()).isEqualTo("DISABLED");
		verify(revokeUserSessions).execute(user.id());
	}

	@Test
	void disableUser_aSiMismo_falla409SinRevocar() {
		DisableUserUseCase useCase = new DisableUserUseCase(userRepository, revokeUserSessions, clock);

		assertThatThrownBy(() -> useCase.execute(new DisableUserCommand(companyId, user.id(), user.id())))
				.isInstanceOf(SelfModificationNotAllowedException.class)
				.extracting("code").isEqualTo("USER_SELF_MODIFICATION");
		verifyNoInteractions(revokeUserSessions);
	}

	@Test
	void enableUser_habilita() {
		user.disable(actorId, NOW);

		UserResult result = new EnableUserUseCase(userRepository, clock).execute(new UserRef(companyId, user.id()));

		assertThat(result.status()).isEqualTo("ACTIVE");
	}

	@Test
	void resetPassword_obligaACambiarlaYRevocaSesiones() {
		user.changePassword(true, false, "hash:propia123", NOW);

		new ResetUserPasswordUseCase(userRepository, new FakePasswordHasher(), revokeUserSessions, clock)
				.execute(new ResetUserPasswordCommand(companyId, user.id(), "nueva1234"));

		assertThat(user.passwordHash()).isEqualTo("hash:nueva1234");
		assertThat(user.mustChangePassword()).isTrue();
		verify(userRepository).save(user);
		verify(revokeUserSessions).execute(user.id());
	}

	@Test
	void resetPassword_deOtraEmpresa_esNoEncontrado() {
		ResetUserPasswordUseCase useCase = new ResetUserPasswordUseCase(userRepository, new FakePasswordHasher(),
				revokeUserSessions, clock);

		assertThatThrownBy(() -> useCase.execute(
				new ResetUserPasswordCommand(UUID.randomUUID(), user.id(), "nueva1234")))
				.isInstanceOf(UserNotFoundException.class);
		verifyNoInteractions(revokeUserSessions);
	}

	@Test
	void countUsersByCompany_completaConCero() {
		UUID other = UUID.randomUUID();
		when(userRepository.countByCompanyIds(List.of(companyId, other))).thenReturn(Map.of(companyId, 3L));

		Map<UUID, Long> counts = new CountUsersByCompanyUseCase(userRepository).execute(List.of(companyId, other));

		assertThat(counts).containsEntry(companyId, 3L).containsEntry(other, 0L);
	}

	@Test
	void listCompanyUsers_devuelveLosDeLaEmpresa() {
		when(userRepository.findAllByCompanyId(companyId)).thenReturn(List.of(user));

		assertThat(new ListCompanyUsersUseCase(userRepository).execute(companyId))
				.extracting(UserResult::email).containsExactly(user.email());
	}
}
