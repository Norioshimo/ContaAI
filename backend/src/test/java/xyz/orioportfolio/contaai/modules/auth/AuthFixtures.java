package xyz.orioportfolio.contaai.modules.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.auth.domain.port.TokenPolicy;
import xyz.orioportfolio.contaai.modules.companies.application.result.CompanyResult;
import xyz.orioportfolio.contaai.modules.users.application.result.UserAccountResult;

/** Datos de prueba del módulo auth. */
public final class AuthFixtures {

	public static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
	public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
	public static final TokenPolicy POLICY = new TokenPolicy() {
		@Override
		public Duration accessTokenTtl() {
			return Duration.ofMinutes(15);
		}

		@Override
		public Duration refreshTokenTtl() {
			return Duration.ofDays(7);
		}
	};

	private AuthFixtures() {
	}

	public static UserAccountResult account(UUID companyId, boolean active, boolean mustChangePassword) {
		return new UserAccountResult(UUID.randomUUID(), companyId, "Ana", "ana@acme.com",
				companyId == null ? "SUPER_ADMIN" : "ADMIN", active, mustChangePassword);
	}

	public static CompanyResult company(UUID id, boolean active) {
		return new CompanyResult(id, "Acme", "Acme S.A.", "20123456789", active ? "ACTIVE" : "SUSPENDED", active);
	}
}
