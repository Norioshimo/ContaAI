package xyz.orioportfolio.contaai.modules.chat.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;
import xyz.orioportfolio.contaai.modules.chat.domain.model.Message;
import xyz.orioportfolio.contaai.modules.chat.domain.model.MessageSource;
import jakarta.persistence.EntityManager;
import xyz.orioportfolio.contaai.TestcontainersConfig;
import xyz.orioportfolio.contaai.shared.util.PageQuery;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ TestcontainersConfig.class, ConversationRepositoryAdapter.class })
class ConversationRepositoryAdapterTest {

	private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.MICROS);

	@Autowired
	private ConversationRepositoryAdapter adapter;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	private UUID company;
	private UUID user;
	private UUID otherUser;

	@BeforeEach
	void setUp() {
		company = UUID.randomUUID();
		jdbcTemplate.update("INSERT INTO company (id, name) VALUES (?, 'Empresa')", company);
		user = insertUser();
		otherUser = insertUser();
	}

	@Test
	void guardaElAgregadoCompletoYLoRecuperaEnOrden() {
		Conversation conversation = Conversation.start(company, user, NOW);
		adapter.save(conversation);
		conversation.addExchange("Primera", "R1", true,
				List.of(MessageSource.create(2, null, null, "b.pdf", 3, 0.9, "dos"),
						MessageSource.create(1, null, null, "a.pdf", null, 0.8, "uno")),
				NOW.plusSeconds(1), NOW.plusSeconds(1));
		adapter.save(conversation);
		entityManager.clear();

		Conversation reloaded = adapter.findByIdAndOwner(conversation.id(), user, company).orElseThrow();
		reloaded.addExchange("Segunda", "R2", false, List.of(), NOW.plusSeconds(2), NOW.plusSeconds(2));
		adapter.save(reloaded);
		entityManager.clear();

		Conversation found = adapter.findByIdAndOwner(conversation.id(), user, company).orElseThrow();
		assertThat(found.title()).isEqualTo("Primera");
		assertThat(found.updatedAt()).isEqualTo(NOW.plusSeconds(2));
		assertThat(found.messages()).extracting(Message::content).containsExactly("Primera", "R1", "Segunda", "R2");
		assertThat(found.messages().get(1).sources()).extracting(MessageSource::ref).containsExactly(1, 2);
		assertThat(found.messages().get(1).sources()).extracting(MessageSource::relevanceScore)
				.containsExactly(0.8, 0.9);
	}

	@Test
	void findByIdAndOwner_deOtroUsuarioUOtraEmpresa_devuelveVacio() {
		Conversation conversation = Conversation.start(company, user, NOW);
		adapter.save(conversation);

		assertThat(adapter.findByIdAndOwner(conversation.id(), otherUser, company)).isEmpty();
		assertThat(adapter.findByIdAndOwner(conversation.id(), user, UUID.randomUUID())).isEmpty();
	}

	@Test
	void findAllByOwner_soloLasPropiasPorUpdatedAtDesc() {
		Conversation old = Conversation.start(company, user, NOW.minusSeconds(60));
		Conversation recent = Conversation.start(company, user, NOW);
		adapter.save(old);
		adapter.save(recent);
		adapter.save(Conversation.start(company, otherUser, NOW));

		var page = adapter.findAllByOwner(user, company, PageQuery.of(0, 10));

		assertThat(page.content()).extracting(Conversation::id).containsExactly(recent.id(), old.id());
		assertThat(page.totalElements()).isEqualTo(2);
	}

	@Test
	void cuentaLasDeLaEmpresaYLasDelDueno() {
		adapter.save(Conversation.start(company, user, NOW));
		adapter.save(Conversation.start(company, user, NOW));
		adapter.save(Conversation.start(company, otherUser, NOW));

		assertThat(adapter.countByCompany(company)).isEqualTo(3);
		assertThat(adapter.countByOwner(user, company)).isEqualTo(2);
		assertThat(adapter.countByCompany(UUID.randomUUID())).isZero();
		assertThat(adapter.countByOwner(user, UUID.randomUUID())).isZero();
	}

	@Test
	void delete_borraMensajesYFuentesEnCascada() {
		Conversation conversation = Conversation.start(company, user, NOW);
		conversation.addExchange("P", "R", true,
				List.of(MessageSource.create(1, null, null, "a.pdf", 1, 0.8, "uno")), NOW, NOW);
		adapter.save(conversation);

		adapter.delete(conversation);

		assertThat(adapter.findByIdAndOwner(conversation.id(), user, company)).isEmpty();
		assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM message WHERE conversation_id = ?",
				Integer.class, conversation.id())).isZero();
		assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM message_source", Integer.class)).isZero();
	}

	private UUID insertUser() {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO app_user (id, company_id, name, email, password_hash, role, status, must_change_password)
				VALUES (?, ?, 'Usuario', ?, 'hash', 'USER', 'ACTIVE', false)""", id, company, id + "@test.com");
		return id;
	}
}
