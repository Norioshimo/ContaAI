package xyz.orioportfolio.contaai.modules.users.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.users.UserFixtures;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserNotFoundException;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserStatus;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

class GetUserAccountUseCaseTest {

	private final UserRepository userRepository = mock(UserRepository.class);
	private final GetUserAccountUseCase useCase = new GetUserAccountUseCase(userRepository);

	@Test
	void existente_devuelveLaCuenta() {
		User user = UserFixtures.admin("x", UserStatus.ACTIVE);
		when(userRepository.findById(user.id())).thenReturn(Optional.of(user));

		assertThat(useCase.execute(user.id()).email()).isEqualTo("ana@acme.com");
	}

	@Test
	void inexistente_lanzaUserNotFound() {
		UUID id = UUID.randomUUID();
		when(userRepository.findById(id)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> useCase.execute(id)).isInstanceOf(UserNotFoundException.class);
	}
}
