package xyz.orioportfolio.contaai.modules.users.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.users.UserFixtures;
import xyz.orioportfolio.contaai.modules.users.domain.exception.InvalidCurrentPasswordException;
import xyz.orioportfolio.contaai.modules.users.domain.exception.PasswordReuseException;

class UserTest {

	private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");

	@Test
	void changePassword_actualizaHashYQuitaLaObligacion() {
		User user = UserFixtures.admin("vieja123", UserStatus.ACTIVE);

		user.changePassword(true, false, "hash:nueva123", NOW);

		assertThat(user.passwordHash()).isEqualTo("hash:nueva123");
		assertThat(user.mustChangePassword()).isFalse();
		assertThat(user.updatedAt()).isEqualTo(NOW);
	}

	@Test
	void changePassword_conActualIncorrecta_falla() {
		User user = UserFixtures.admin("vieja123", UserStatus.ACTIVE);

		assertThatThrownBy(() -> user.changePassword(false, false, "hash:nueva123", NOW))
				.isInstanceOf(InvalidCurrentPasswordException.class)
				.extracting("code").isEqualTo("INVALID_CURRENT_PASSWORD");
		assertThat(user.passwordHash()).isEqualTo("hash:vieja123");
		assertThat(user.mustChangePassword()).isTrue();
	}

	@Test
	void changePassword_conLaMismaContrasena_falla() {
		User user = UserFixtures.admin("vieja123", UserStatus.ACTIVE);

		assertThatThrownBy(() -> user.changePassword(true, true, "hash:vieja123", NOW))
				.isInstanceOf(PasswordReuseException.class)
				.extracting("code").isEqualTo("PASSWORD_REUSED");
	}

	@Test
	void soloElSuperAdminNoTieneEmpresa() {
		Instant t = UserFixtures.CREATED_AT;
		assertThatThrownBy(() -> User.restore(UUID.randomUUID(), null, "Ana", "a@a.com", "h", UserRole.ADMIN,
				UserStatus.ACTIVE, false, t, t)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> User.restore(UUID.randomUUID(), UUID.randomUUID(), "Root", "r@a.com", "h",
				UserRole.SUPER_ADMIN, UserStatus.ACTIVE, false, t, t)).isInstanceOf(IllegalArgumentException.class);
		assertThat(User.restore(UUID.randomUUID(), null, "Root", "r@a.com", "h", UserRole.SUPER_ADMIN,
				UserStatus.ACTIVE, false, t, t).companyId()).isNull();
	}

	@Test
	void isActive_dependeDelEstado() {
		assertThat(UserFixtures.admin("x", UserStatus.ACTIVE).isActive()).isTrue();
		assertThat(UserFixtures.admin("x", UserStatus.DISABLED).isActive()).isFalse();
	}
}
