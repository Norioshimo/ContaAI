package xyz.orioportfolio.contaai.modules.users.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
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
import xyz.orioportfolio.contaai.modules.users.domain.port.UserSearchFilter;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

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

	@Test
	void findByIdAndCompanyId_soloEncuentraEnSuEmpresa() {
		UUID companyA = insertCompany();
		UUID companyB = insertCompany();
		User user = adapter.save(user(companyA, "luis@a.com"));

		assertThat(adapter.findByIdAndCompanyId(user.id(), companyA)).isPresent();
		assertThat(adapter.findByIdAndCompanyId(user.id(), companyB)).isEmpty();
	}

	@Test
	void existsByEmail_noDistingueMayusculas() {
		adapter.save(user(insertCompany(), "existe@acme.com"));

		assertThat(adapter.existsByEmail("EXISTE@acme.com")).isTrue();
		assertThat(adapter.existsByEmail("otro@acme.com")).isFalse();
	}

	@Test
	void search_filtraPorEmpresaTextoRolYEstado() {
		UUID companyA = insertCompany();
		UUID companyB = insertCompany();
		adapter.save(user(companyA, "ana@a.com", "Ana", UserRole.ADMIN, UserStatus.ACTIVE));
		adapter.save(user(companyA, "beto@a.com", "Beto", UserRole.MANAGER, UserStatus.ACTIVE));
		adapter.save(user(companyA, "carla@a.com", "Carla", UserRole.USER, UserStatus.DISABLED));
		adapter.save(user(companyB, "ana@b.com", "Ana B", UserRole.ADMIN, UserStatus.ACTIVE));

		PageResult<User> all = adapter.search(companyA, UserSearchFilter.none(), new PageQuery(0, 10));
		assertThat(all.content()).extracting(User::name).containsExactly("Ana", "Beto", "Carla");
		assertThat(all.totalElements()).isEqualTo(3);

		assertThat(adapter.search(companyA, new UserSearchFilter("ANA", null, null), new PageQuery(0, 10)).content())
				.extracting(User::email).containsExactly("ana@a.com");
		assertThat(adapter.search(companyA, new UserSearchFilter(null, UserRole.MANAGER, null), new PageQuery(0, 10))
				.content()).extracting(User::name).containsExactly("Beto");
		assertThat(adapter.search(companyA, new UserSearchFilter(null, null, UserStatus.DISABLED),
				new PageQuery(0, 10)).content()).extracting(User::name).containsExactly("Carla");

		PageResult<User> secondPage = adapter.search(companyA, UserSearchFilter.none(), new PageQuery(1, 2));
		assertThat(secondPage.content()).extracting(User::name).containsExactly("Carla");
		assertThat(secondPage.totalPages()).isEqualTo(2);
	}

	@Test
	void findAllByCompanyId_soloDeEsaEmpresa() {
		UUID companyA = insertCompany();
		UUID companyB = insertCompany();
		adapter.save(user(companyA, "z@a.com", "Zoe", UserRole.USER, UserStatus.ACTIVE));
		adapter.save(user(companyA, "a@a.com", "Abel", UserRole.ADMIN, UserStatus.ACTIVE));
		adapter.save(user(companyB, "b@b.com", "Bruno", UserRole.ADMIN, UserStatus.ACTIVE));

		assertThat(adapter.findAllByCompanyId(companyA)).extracting(User::name).containsExactly("Abel", "Zoe");
	}

	@Test
	void countByCompanyIds_cuentaEnUnaConsulta() {
		UUID companyA = insertCompany();
		UUID companyB = insertCompany();
		UUID empty = insertCompany();
		adapter.save(user(companyA, "1@a.com"));
		adapter.save(user(companyA, "2@a.com"));
		adapter.save(user(companyB, "1@b.com"));

		Map<UUID, Long> counts = adapter.countByCompanyIds(List.of(companyA, companyB, empty));

		assertThat(counts).containsEntry(companyA, 2L).containsEntry(companyB, 1L).doesNotContainKey(empty);
		assertThat(adapter.countByCompanyIds(List.of())).isEmpty();
	}

	@Test
	void findNamesByIds_devuelveLosNombresEnUnaConsulta() {
		UUID companyId = insertCompany();
		User ana = adapter.save(user(companyId, "ana@n.com", "Ana", UserRole.ADMIN, UserStatus.ACTIVE));
		User luis = adapter.save(user(companyId, "luis@n.com", "Luis", UserRole.USER, UserStatus.ACTIVE));
		UUID missing = UUID.randomUUID();

		Map<UUID, String> names = adapter.findNamesByIds(List.of(ana.id(), luis.id(), missing));

		assertThat(names).containsEntry(ana.id(), "Ana").containsEntry(luis.id(), "Luis").doesNotContainKey(missing);
		assertThat(adapter.findNamesByIds(List.of())).isEmpty();
	}

	private UUID insertCompany() {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("INSERT INTO company (id, name) VALUES (?, ?)", id, "Acme " + id);
		return id;
	}

	private static User user(UUID companyId, String email) {
		return user(companyId, email, "Ana", UserRole.ADMIN, UserStatus.ACTIVE);
	}

	private static User user(UUID companyId, String email, String name, UserRole role, UserStatus status) {
		Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
		return User.restore(UUID.randomUUID(), companyId, name, email, "$2a$10$hash", role, status, true, now, now);
	}
}
