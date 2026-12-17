package xyz.orioportfolio.contaai.modules.auth.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import xyz.orioportfolio.contaai.TestcontainersConfig;
import xyz.orioportfolio.contaai.modules.auth.domain.model.IssuedRefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ TestcontainersConfig.class, RefreshTokenRepositoryAdapter.class })
class RefreshTokenRepositoryAdapterTest {

	private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.MICROS);
	private static final Duration TTL = Duration.ofDays(7);

	@Autowired
	private RefreshTokenRepositoryAdapter adapter;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void guardaSoloElHashYBuscaPorEl() {
		UUID userId = insertUser(insertCompany());
		IssuedRefreshToken issued = RefreshToken.issue(userId, TTL, NOW);

		adapter.save(issued.token());

		RefreshToken found = adapter.findByHash(RefreshToken.hash(issued.value())).orElseThrow();
		assertThat(found.userId()).isEqualTo(userId);
		assertThat(found.isUsable(NOW)).isTrue();
		String stored = jdbcTemplate.queryForObject("SELECT token_hash FROM refresh_token WHERE id = ?",
				String.class, found.id());
		assertThat(stored).matches("[0-9a-f]{64}").isNotEqualTo(issued.value());
	}

	@Test
	void save_persisteLaRevocacion() {
		UUID userId = insertUser(insertCompany());
		RefreshToken token = adapter.save(RefreshToken.issue(userId, TTL, NOW).token());

		token.revoke(NOW);
		adapter.save(token);

		assertThat(adapter.findByHash(token.tokenHash()).orElseThrow().isUsable(NOW)).isFalse();
	}

	@Test
	void revokeAllByUserExcept_conservaLaSesionActual() {
		UUID userId = insertUser(insertCompany());
		RefreshToken kept = adapter.save(RefreshToken.issue(userId, TTL, NOW).token());
		RefreshToken other = adapter.save(RefreshToken.issue(userId, TTL, NOW).token());

		adapter.revokeAllByUserExcept(userId, kept.tokenHash(), NOW);

		assertThat(adapter.findByHash(kept.tokenHash()).orElseThrow().isUsable(NOW)).isTrue();
		assertThat(adapter.findByHash(other.tokenHash()).orElseThrow().isUsable(NOW)).isFalse();
	}

	@Test
	void revokeAllByUser_soloAfectaAEseUsuario() {
		UUID companyId = insertCompany();
		UUID userId = insertUser(companyId);
		UUID otherUserId = insertUser(companyId);
		RefreshToken mine = adapter.save(RefreshToken.issue(userId, TTL, NOW).token());
		RefreshToken theirs = adapter.save(RefreshToken.issue(otherUserId, TTL, NOW).token());

		adapter.revokeAllByUser(userId, NOW);

		assertThat(adapter.findByHash(mine.tokenHash()).orElseThrow().isUsable(NOW)).isFalse();
		assertThat(adapter.findByHash(theirs.tokenHash()).orElseThrow().isUsable(NOW)).isTrue();
	}

	@Test
	void revokeAllByCompany_soloAfectaALaEmpresa() {
		UUID companyId = insertCompany();
		RefreshToken inCompany = adapter.save(RefreshToken.issue(insertUser(companyId), TTL, NOW).token());
		RefreshToken elsewhere = adapter.save(RefreshToken.issue(insertUser(insertCompany()), TTL, NOW).token());

		adapter.revokeAllByCompany(companyId, NOW);

		assertThat(adapter.findByHash(inCompany.tokenHash()).orElseThrow().isUsable(NOW)).isFalse();
		assertThat(adapter.findByHash(elsewhere.tokenHash()).orElseThrow().isUsable(NOW)).isTrue();
	}

	private UUID insertCompany() {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("INSERT INTO company (id, name) VALUES (?, ?)", id, "Empresa " + id);
		return id;
	}

	private UUID insertUser(UUID companyId) {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO app_user (id, company_id, name, email, password_hash, role)
				VALUES (?, ?, 'Usuario', ?, 'hash', 'USER')""", id, companyId, id + "@acme.com");
		return id;
	}
}
