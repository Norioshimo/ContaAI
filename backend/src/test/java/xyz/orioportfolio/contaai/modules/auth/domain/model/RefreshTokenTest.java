package xyz.orioportfolio.contaai.modules.auth.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class RefreshTokenTest {

	private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
	private static final Duration TTL = Duration.ofDays(7);

	@Test
	void issue_generaValorAleatorioYGuardaSoloSuHash() {
		UUID userId = UUID.randomUUID();

		IssuedRefreshToken issued = RefreshToken.issue(userId, TTL, NOW);

		assertThat(issued.value()).matches("[A-Za-z0-9_-]{43}");
		assertThat(issued.token().tokenHash()).matches("[0-9a-f]{64}")
				.isEqualTo(RefreshToken.hash(issued.value()))
				.isNotEqualTo(issued.value());
		assertThat(issued.token().userId()).isEqualTo(userId);
		assertThat(issued.token().expiresAt()).isEqualTo(NOW.plus(TTL));
		assertThat(issued.token().revokedAt()).isNull();
	}

	@Test
	void issue_cadaTokenEsDistinto() {
		UUID userId = UUID.randomUUID();
		assertThat(RefreshToken.issue(userId, TTL, NOW).value())
				.isNotEqualTo(RefreshToken.issue(userId, TTL, NOW).value());
	}

	@Test
	void isUsable_antesDeVencerYSinRevocar() {
		RefreshToken token = RefreshToken.issue(UUID.randomUUID(), TTL, NOW).token();

		assertThat(token.isUsable(NOW)).isTrue();
		assertThat(token.isUsable(NOW.plus(TTL).minusSeconds(1))).isTrue();
		assertThat(token.isUsable(NOW.plus(TTL))).isFalse();
	}

	@Test
	void revoke_loDejaInutilizableYConservaLaPrimeraFecha() {
		RefreshToken token = RefreshToken.issue(UUID.randomUUID(), TTL, NOW).token();

		token.revoke(NOW.plusSeconds(10));
		token.revoke(NOW.plusSeconds(20));

		assertThat(token.isUsable(NOW.plusSeconds(30))).isFalse();
		assertThat(token.revokedAt()).isEqualTo(NOW.plusSeconds(10));
	}

	@Test
	void hash_esDeterministico() {
		assertThat(RefreshToken.hash("abc"))
				.isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
	}
}
