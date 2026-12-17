package xyz.orioportfolio.contaai.modules.users.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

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
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserRole;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserStatus;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ TestcontainersConfig.class, UserRepositoryAdapter.class })
class UserRepositoryAdapterTest {

	@Autowired
	private UserRepositoryAdapter adapter;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void guardaYBuscaPorId() {
		UUID companyId = insertCompany();
		User user = user(companyId, "ana@acme.com");

		adapter.save(user);

		User found = adapter.findById(user.id()).orElseThrow();
		assertThat(found.companyId()).isEqualTo(companyId);
		assertThat(found.email()).isEqualTo("ana@acme.com");
		assertThat(found.role()).isEqualTo(UserRole.ADMIN);
		assertThat(found.status()).isEqualTo(UserStatus.ACTIVE);
		assertThat(found.mustChangePassword()).isTrue();
	}

	@Test
	void findByEmail_noDistingueMayusculas() {
		UUID companyId = insertCompany();
		User user = user(companyId, "Admin@X.com");
		adapter.save(user);

		assertThat(adapter.findByEmail("admin@x.com")).map(User::id).contains(user.id());
		assertThat(adapter.findByEmail("ADMIN@X.COM")).map(User::id).contains(user.id());
	}

	@Test
	void findByEmail_inexistente_devuelveVacio() {
		assertThat(adapter.findByEmail("nadie@acme.com")).isEmpty();
	}

	private UUID insertCompany() {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("INSERT INTO company (id, name) VALUES (?, ?)", id, "Acme " + id);
		return id;
	}

	private static User user(UUID companyId, String email) {
		Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
		return User.restore(UUID.randomUUID(), companyId, "Ana", email, "$2a$10$hash", UserRole.ADMIN,
				UserStatus.ACTIVE, true, now, now);
	}
}
