package xyz.orioportfolio.contaai.modules.users.application.usecase;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.users.application.result.UserAccountResult;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

/**
 * Comprueba email y contraseña. Devuelve la cuenta si coinciden (sin mirar su estado) y vacío si no:
 * decidir el error le corresponde al módulo que llama.
 */
@Service
public class VerifyCredentialsUseCase {

	private final UserRepository userRepository;
	private final PasswordHasher passwordHasher;
	/** Hash de relleno: si el email no existe se compara igual, para no revelarlo por el tiempo de respuesta. */
	private final String dummyHash;

	public VerifyCredentialsUseCase(UserRepository userRepository, PasswordHasher passwordHasher) {
		this.userRepository = userRepository;
		this.passwordHasher = passwordHasher;
		this.dummyHash = passwordHasher.hash("dummy-password-for-timing");
	}

	@Transactional(readOnly = true)
	public Optional<UserAccountResult> execute(String email, String rawPassword) {
		Optional<User> user = userRepository.findByEmail(email);
		boolean matches = passwordHasher.matches(rawPassword, user.map(User::passwordHash).orElse(dummyHash));
		return user.filter(found -> matches).map(UserAccountResult::from);
	}
}
