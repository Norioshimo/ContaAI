package xyz.orioportfolio.contaai.modules.users.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.users.UserFixtures;
import xyz.orioportfolio.contaai.modules.users.UserFixtures.FakePasswordHasher;
import xyz.orioportfolio.contaai.modules.users.application.result.UserAccountResult;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserStatus;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

class VerifyCredentialsUseCaseTest {

	private UserRepository userRepository;
	private VerifyCredentialsUseCase useCase;

	@BeforeEach
	void setUp() {
		userRepository = mock(UserRepository.class);
		useCase = new VerifyCredentialsUseCase(userRepository, new FakePasswordHasher());
	}

	@Test
	void credencialesCorrectas_devuelveLaCuenta() {
		User user = UserFixtures.admin("secreta1", UserStatus.ACTIVE);
		when(userRepository.findByEmail("ana@acme.com")).thenReturn(Optional.of(user));

		Optional<UserAccountResult> result = useCase.execute("ana@acme.com", "secreta1");

		assertThat(result).isPresent();
		assertThat(result.get().id()).isEqualTo(user.id());
		assertThat(result.get().role()).isEqualTo("ADMIN");
		assertThat(result.get().active()).isTrue();
		assertThat(result.get().mustChangePassword()).isTrue();
	}

	@Test
	void contrasenaIncorrecta_devuelveVacio() {
		User user = UserFixtures.admin("secreta1", UserStatus.ACTIVE);
		when(userRepository.findByEmail("ana@acme.com")).thenReturn(Optional.of(user));

		assertThat(useCase.execute("ana@acme.com", "otra")).isEmpty();
	}

	@Test
	void emailInexistente_devuelveVacio() {
		when(userRepository.findByEmail("nadie@acme.com")).thenReturn(Optional.empty());

		assertThat(useCase.execute("nadie@acme.com", "secreta1")).isEmpty();
	}

	@Test
	void usuarioDeshabilitado_devuelveLaCuentaInactiva() {
		User user = UserFixtures.admin("secreta1", UserStatus.DISABLED);
		when(userRepository.findByEmail("ana@acme.com")).thenReturn(Optional.of(user));

		assertThat(useCase.execute("ana@acme.com", "secreta1")).get()
				.extracting(UserAccountResult::active).isEqualTo(false);
	}
}
