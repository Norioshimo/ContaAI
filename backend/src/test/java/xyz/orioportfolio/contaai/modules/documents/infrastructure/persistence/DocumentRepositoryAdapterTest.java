package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import xyz.orioportfolio.contaai.TestcontainersConfig;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentFilename;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ TestcontainersConfig.class, DocumentRepositoryAdapter.class })
class DocumentRepositoryAdapterTest {

	private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.MICROS);

	@Autowired
	private DocumentRepositoryAdapter adapter;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private UUID companyA;
	private UUID companyB;
	private UUID userA;
	private UUID userB;

	@BeforeEach
	void setUp() {
		companyA = insertCompany();
		companyB = insertCompany();
		userA = insertUser(companyA);
		userB = insertUser(companyB);
	}

	@Test
	void guardaYBuscaPorIdYEmpresa() {
		Document document = document(companyA, userA, "Políticas IVA.pdf", checksum('1'), NOW);

		adapter.save(document);

		Document found = adapter.findByIdAndCompanyId(document.id(), companyA).orElseThrow();
		assertThat(found.filename().value()).isEqualTo("Políticas IVA.pdf");
		assertThat(found.fileType()).isEqualTo(FileType.PDF);
		assertThat(found.mimeType()).isEqualTo("application/pdf");
		assertThat(found.fileSize()).isEqualTo(1234);
		assertThat(found.checksumSha256()).isEqualTo(checksum('1'));
		assertThat(found.storageKey()).isEqualTo(document.storageKey());
		assertThat(found.status()).isEqualTo(DocumentStatus.PENDING);
		assertThat(found.attempts()).isZero();
		assertThat(found.createdAt()).isEqualTo(NOW);
	}

	@Test
	void findByIdAndCompanyId_deOtraEmpresa_devuelveVacio() {
		Document document = adapter.save(document(companyA, userA, "a.pdf", checksum('1'), NOW));

		assertThat(adapter.findByIdAndCompanyId(document.id(), companyB)).isEmpty();
	}

	@Test
	void findByChecksum_soloEnLaMismaEmpresa() {
		Document document = adapter.save(document(companyA, userA, "a.pdf", checksum('2'), NOW));

		assertThat(adapter.findByChecksum(companyA, checksum('2'))).map(Document::id).contains(document.id());
		assertThat(adapter.findByChecksum(companyB, checksum('2'))).isEmpty();
	}

	@Test
	void mismoChecksumEnOtraEmpresa_sePermite() {
		adapter.save(document(companyA, userA, "a.pdf", checksum('3'), NOW));
		adapter.save(document(companyB, userB, "a.pdf", checksum('3'), NOW));

		assertThat(adapter.findByChecksum(companyB, checksum('3'))).isPresent();
	}

	@Test
	void countByStatus_cuentaSoloLosDeLaEmpresa() {
		adapter.save(document(companyA, userA, "a.pdf", checksum('a'), NOW));
		adapter.save(document(companyA, userA, "b.pdf", checksum('b'), NOW));
		adapter.save(document(companyB, userB, "c.pdf", checksum('c'), NOW));

		assertThat(adapter.countByStatus(companyA)).containsExactly(Map.entry(DocumentStatus.PENDING, 2L));
		assertThat(adapter.countByStatus(UUID.randomUUID())).isEmpty();
	}

	@Test
	void search_filtraPorEmpresaEstadoYTextoOrdenandoPorFechaDesc() {
		Document viejo = adapter.save(document(companyA, userA, "Factura Enero.pdf", checksum('4'), NOW.minusSeconds(60)));
		Document nuevo = adapter.save(document(companyA, userA, "factura febrero.txt", checksum('5'), NOW));
		adapter.save(document(companyA, userA, "Contrato.docx", checksum('6'), NOW));
		adapter.save(document(companyB, userB, "Factura B.pdf", checksum('7'), NOW));
		Document completado = Document.restore(Document.newId(), companyA, userA, DocumentFilename.sanitize("Factura X.pdf"),
				FileType.PDF, "application/pdf", 10, checksum('8'), "k/x.pdf", DocumentStatus.COMPLETED, 3, null, 1, NOW,
				NOW, NOW, NOW);
		adapter.save(completado);

		PageResult<Document> pendientes = adapter.search(companyA, DocumentStatus.PENDING, "FACTURA", PageQuery.of(0, 10));

		assertThat(pendientes.content()).extracting(Document::id).containsExactly(nuevo.id(), viejo.id());
		assertThat(pendientes.totalElements()).isEqualTo(2);

		PageResult<Document> todos = adapter.search(companyA, null, null, PageQuery.of(0, 2));
		assertThat(todos.totalElements()).isEqualTo(4);
		assertThat(todos.content()).hasSize(2);

		assertThat(adapter.search(companyA, DocumentStatus.COMPLETED, null, PageQuery.of(0, 10)).content())
				.extracting(Document::id).containsExactly(completado.id());
	}

	@Test
	void delete_soloBorraEnLaEmpresaIndicada() {
		Document document = adapter.save(document(companyA, userA, "a.pdf", checksum('9'), NOW));

		adapter.delete(document.id(), companyB);
		assertThat(adapter.findByIdAndCompanyId(document.id(), companyA)).isPresent();

		adapter.delete(document.id(), companyA);
		assertThat(adapter.findByIdAndCompanyId(document.id(), companyA)).isEmpty();
	}

	@Test
	void claimNextPending_tomaElMasAntiguoYLoDejaEnProcessing() {
		Document nuevo = adapter.save(document(companyA, userA, "nuevo.pdf", checksum('a'), NOW));
		Document viejo = adapter.save(document(companyB, userB, "viejo.pdf", checksum('b'), NOW.minusSeconds(60)));

		Document claimed = adapter.claimNextPending().orElseThrow();

		assertThat(claimed.id()).isEqualTo(viejo.id());
		assertThat(claimed.status()).isEqualTo(DocumentStatus.PROCESSING);
		assertThat(claimed.attempts()).isEqualTo(1);
		assertThat(claimed.processingStartedAt()).isNotNull();

		assertThat(adapter.claimNextPending()).map(Document::id).contains(nuevo.id());
		assertThat(adapter.claimNextPending()).isEmpty();
	}

	@Test
	void findStaleProcessing_soloLosProcessingAnterioresALaFecha() {
		Document colgado = adapter.save(withState(companyA, userA, checksum('c'), DocumentStatus.PROCESSING,
				NOW.minus(20, ChronoUnit.MINUTES)));
		adapter.save(withState(companyA, userA, checksum('d'), DocumentStatus.PROCESSING, NOW.minus(1, ChronoUnit.MINUTES)));
		adapter.save(withState(companyA, userA, checksum('e'), DocumentStatus.FAILED, NOW.minus(30, ChronoUnit.MINUTES)));

		assertThat(adapter.findStaleProcessing(NOW.minus(15, ChronoUnit.MINUTES))).extracting(Document::id)
				.containsExactly(colgado.id());
	}

	private static Document withState(UUID companyId, UUID userId, String checksum, DocumentStatus status,
			Instant processingStartedAt) {
		UUID id = Document.newId();
		return Document.restore(id, companyId, userId, DocumentFilename.sanitize("x.pdf"), FileType.PDF,
				"application/pdf", 10, checksum, companyId + "/" + id + ".pdf", status, null, null, 1,
				processingStartedAt, null, NOW, NOW);
	}

	private static Document document(UUID companyId, UUID userId, String name, String checksum, Instant createdAt) {
		UUID id = Document.newId();
		DocumentFilename filename = DocumentFilename.sanitize(name);
		FileType type = FileType.fromFilename(filename);
		return Document.create(id, companyId, userId, filename, type, type.mimeType(), 1234, checksum,
				companyId + "/" + id + "." + type.extension(), createdAt);
	}

	private static String checksum(char c) {
		return String.valueOf(c).repeat(64);
	}

	private UUID insertCompany() {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("INSERT INTO company (id, name) VALUES (?, ?)", id, "Acme " + id);
		return id;
	}

	private UUID insertUser(UUID companyId) {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("INSERT INTO app_user (id, company_id, name, email, password_hash, role) "
				+ "VALUES (?, ?, ?, ?, ?, 'MANAGER')", id, companyId, "Ana", id + "@acme.com", "x");
		return id;
	}
}
