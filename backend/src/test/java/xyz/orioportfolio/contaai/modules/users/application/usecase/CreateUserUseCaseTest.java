package xyz.orioportfolio.contaai.modules.users.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import xyz.orioportfolio.contaai.modules.users.UserFixtures.FakePasswordHasher;
import xyz.orioportfolio.contaai.modules.users.application.command.CreateUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserEmailAlreadyExistsException;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserRole;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

class CreateUserUseCaseTest {

	private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
	private static final UUID COMPANY_ID = UUID.randomUUID();

	private UserRepository userRepository;
	private CreateUserUseCase useCase;

	@BeforeEach
	void setUp() {
		userRepository = mock(UserRepository.class);
		when(userRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		useCase = new CreateUserUseCase(userRepository, new FakePasswordHasher(), Clock.fixed(NOW, ZoneOffset.UTC));
	}

	@Test
	void creaElUsuarioConContrasenaHasheadaYCambioObligatorio() {
		UserResult result = useCase.execute(
				new CreateUserCommand(COMPANY_ID, "Luis", "Luis@Acme.com", "MANAGER", "inicial123"));

		ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(saved.capture());
		assertThat(saved.getValue().companyId()).isEqualTo(COMPANY_ID);
		assertThat(saved.getValue().passwordHash()).isEqualTo("hash:inicial123");
		assertThat(saved.getValue().role()).isEqualTo(UserRole.MANAGER);
		assertThat(result.email()).isEqualTo("luis@acme.com");
		assertThat(result.role()).isEqualTo("MANAGER");
		assertThat(result.status()).isEqualTo("ACTIVE");
		assertThat(result.mustChangePassword()).isTrue();
		assertThat(result.createdAt()).isEqualTo(NOW);
	}

	@Test
	void emailRepetido_falla409SinGuardar() {
		when(userRepository.existsByEmail("ana@acme.com")).thenReturn(true);

		assertThatThrownBy(() -> useCase.execute(
				new CreateUserCommand(COMPANY_ID, "Ana", " ANA@acme.com ", "USER", "inicial123")))
				.isInstanceOf(UserEmailAlreadyExistsException.class)
				.extracting("code").isEqualTo("USER_EMAIL_ALREADY_EXISTS");
		verify(userRepository, never()).save(any());
	}
}
