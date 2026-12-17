package xyz.orioportfolio.contaai.modules.users.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.users.UserFixtures;
import xyz.orioportfolio.contaai.modules.users.domain.exception.InvalidCurrentPasswordException;
import xyz.orioportfolio.contaai.modules.users.domain.exception.PasswordReuseException;
import xyz.orioportfolio.contaai.modules.users.domain.exception.SelfModificationNotAllowedException;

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

	@Test
	void create_quedaActivoYObligadoACambiarLaContrasena() {
		UUID companyId = UUID.randomUUID();

		User user = User.create(companyId, "  Luis ", " Luis@Acme.COM ", "hash:inicial1", UserRole.USER, NOW);

		assertThat(user.id()).isNotNull();
		assertThat(user.companyId()).isEqualTo(companyId);
		assertThat(user.name()).isEqualTo("Luis");
		assertThat(user.email()).isEqualTo("luis@acme.com");
		assertThat(user.role()).isEqualTo(UserRole.USER);
		assertThat(user.status()).isEqualTo(UserStatus.ACTIVE);
		assertThat(user.mustChangePassword()).isTrue();
		assertThat(user.createdAt()).isEqualTo(NOW);
	}

	@Test
	void create_comoSuperAdminOSinEmpresa_falla() {
		assertThatThrownBy(() -> User.create(UUID.randomUUID(), "Root", "r@a.com", "h", UserRole.SUPER_ADMIN, NOW))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> User.create(null, "Ana", "a@a.com", "h", UserRole.ADMIN, NOW))
				.isInstanceOf(NullPointerException.class);
	}

	@Test
	void rename_cambiaElNombre() {
		User user = UserFixtures.admin("x", UserStatus.ACTIVE);

		user.rename("Ana María", NOW);

		assertThat(user.name()).isEqualTo("Ana María");
		assertThat(user.updatedAt()).isEqualTo(NOW);
		assertThatThrownBy(() -> user.rename(" ", NOW)).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void changeRole_deOtroUsuario_cambiaElRol() {
		User user = UserFixtures.admin("x", UserStatus.ACTIVE);

		user.changeRole(UserRole.MANAGER, UUID.randomUUID(), NOW);

		assertThat(user.role()).isEqualTo(UserRole.MANAGER);
		assertThat(user.updatedAt()).isEqualTo(NOW);
	}

	@Test
	void changeRole_propio_falla() {
		User user = UserFixtures.admin("x", UserStatus.ACTIVE);

		assertThatThrownBy(() -> user.changeRole(UserRole.USER, user.id(), NOW))
				.isInstanceOf(SelfModificationNotAllowedException.class)
				.extracting("code").isEqualTo("USER_SELF_MODIFICATION");
		assertThat(user.role()).isEqualTo(UserRole.ADMIN);
	}

	@Test
	void changeRole_propioAlMismoRol_noHaceNada() {
		User user = UserFixtures.admin("x", UserStatus.ACTIVE);

		user.changeRole(UserRole.ADMIN, user.id(), NOW);

		assertThat(user.role()).isEqualTo(UserRole.ADMIN);
		assertThat(user.updatedAt()).isEqualTo(UserFixtures.CREATED_AT);
	}

	@Test
	void changeRole_aSuperAdmin_falla() {
		User user = UserFixtures.admin("x", UserStatus.ACTIVE);

		assertThatThrownBy(() -> user.changeRole(UserRole.SUPER_ADMIN, UUID.randomUUID(), NOW))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void disableYEnable_deOtroUsuario() {
		User user = UserFixtures.admin("x", UserStatus.ACTIVE);

		user.disable(UUID.randomUUID(), NOW);
		assertThat(user.status()).isEqualTo(UserStatus.DISABLED);
		assertThat(user.isActive()).isFalse();

		user.enable(NOW);
		assertThat(user.status()).isEqualTo(UserStatus.ACTIVE);
	}

	@Test
	void disable_propio_falla() {
		User user = UserFixtures.admin("x", UserStatus.ACTIVE);

		assertThatThrownBy(() -> user.disable(user.id(), NOW))
				.isInstanceOf(SelfModificationNotAllowedException.class);
		assertThat(user.isActive()).isTrue();
	}

	@Test
	void resetPassword_reemplazaElHashYObligaACambiarla() {
		User user = UserFixtures.admin("vieja123", UserStatus.ACTIVE);
		user.changePassword(true, false, "hash:propia123", NOW);

		user.resetPassword("hash:reseteada1", NOW);

		assertThat(user.passwordHash()).isEqualTo("hash:reseteada1");
		assertThat(user.mustChangePassword()).isTrue();
	}
}
