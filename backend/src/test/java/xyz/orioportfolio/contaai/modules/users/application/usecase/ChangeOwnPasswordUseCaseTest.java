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
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.users.UserFixtures;
import xyz.orioportfolio.contaai.modules.users.UserFixtures.FakePasswordHasher;
import xyz.orioportfolio.contaai.modules.users.domain.exception.InvalidCurrentPasswordException;
import xyz.orioportfolio.contaai.modules.users.domain.exception.PasswordReuseException;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserStatus;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

class ChangeOwnPasswordUseCaseTest {

	private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");

	private UserRepository userRepository;
	private ChangeOwnPasswordUseCase useCase;
	private User user;

	@BeforeEach
	void setUp() {
		userRepository = mock(UserRepository.class);
		useCase = new ChangeOwnPasswordUseCase(userRepository, new FakePasswordHasher(),
				Clock.fixed(NOW, ZoneOffset.UTC));
		user = UserFixtures.admin("vieja123", UserStatus.ACTIVE);
		when(userRepository.findById(user.id())).thenReturn(Optional.of(user));
	}

	@Test
	void cambiaLaContrasenaYQuitaLaObligacion() {
		useCase.execute(user.id(), "vieja123", "nueva123");

		verify(userRepository).save(user);
		assertThat(user.passwordHash()).isEqualTo("hash:nueva123");
		assertThat(user.mustChangePassword()).isFalse();
		assertThat(user.updatedAt()).isEqualTo(NOW);
	}

	@Test
	void actualIncorrecta_lanzaYNoGuarda() {
		assertThatThrownBy(() -> useCase.execute(user.id(), "otra", "nueva123"))
				.isInstanceOf(InvalidCurrentPasswordException.class);
		verify(userRepository, never()).save(any());
	}

	@Test
	void nuevaIgualALaActual_lanzaYNoGuarda() {
		assertThatThrownBy(() -> useCase.execute(user.id(), "vieja123", "vieja123"))
				.isInstanceOf(PasswordReuseException.class);
		verify(userRepository, never()).save(any());
	}
}
