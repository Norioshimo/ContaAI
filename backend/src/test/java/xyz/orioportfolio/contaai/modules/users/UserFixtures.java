package xyz.orioportfolio.contaai.modules.users;

import java.time.Instant;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserRole;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserStatus;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;

/** Datos y dobles de prueba del módulo users. */
public final class UserFixtures {

	public static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");

	private UserFixtures() {
	}

	public static User admin(String rawPassword, UserStatus status) {
		return User.restore(UUID.randomUUID(), UUID.randomUUID(), "Ana", "ana@acme.com",
				FakePasswordHasher.PREFIX + rawPassword, UserRole.ADMIN, status, true, CREATED_AT, CREATED_AT);
	}

	/** Hash reversible y rápido, solo para pruebas unitarias. */
	public static final class FakePasswordHasher implements PasswordHasher {

		static final String PREFIX = "hash:";

		@Override
		public String hash(String rawPassword) {
			return PREFIX + rawPassword;
		}

		@Override
		public boolean matches(String rawPassword, String passwordHash) {
			return passwordHash.equals(PREFIX + rawPassword);
		}
	}
}
