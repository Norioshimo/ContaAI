package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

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

import xyz.orioportfolio.contaai.TestcontainersConfig;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentChunk;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentFilename;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;
import xyz.orioportfolio.contaai.modules.documents.domain.model.ScoredChunk;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ TestcontainersConfig.class, DocumentRepositoryAdapter.class, DocumentChunkRepositoryAdapter.class })
class DocumentChunkRepositoryAdapterTest {

	private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.MICROS);

	@Autowired
	private DocumentChunkRepositoryAdapter adapter;

	@Autowired
	private DocumentRepositoryAdapter documentRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private UUID companyA;
	private UUID companyB;
	private Document document;

	@BeforeEach
	void setUp() {
		companyA = insertCompany();
		companyB = insertCompany();
		document = documentRepository.save(document(companyA, insertUser(companyA)));
	}

	@Test
	void guardaYLeeLosChunksOrdenadosConSuVector() {
		adapter.replaceAll(document.id(), List.of(chunk(1, 2, "segundo"), chunk(0, 1, "primero"), chunk(2, null, "tercero")));

		PageResult<DocumentChunk> page = adapter.findByDocument(companyA, document.id(), PageQuery.of(0, 10));

		assertThat(page.totalElements()).isEqualTo(3);
		assertThat(page.content()).extracting(DocumentChunk::chunkIndex).containsExactly(0, 1, 2);
		assertThat(page.content()).extracting(DocumentChunk::pageNumber).containsExactly(1, 2, null);
		DocumentChunk first = page.content().get(0);
		assertThat(first.content()).isEqualTo("primero");
		assertThat(first.companyId()).isEqualTo(companyA);
		assertThat(first.tokenCount()).isEqualTo(5);
		assertThat(first.embedding()).hasSize(768).startsWith(0f, 0.001f);
		assertThat(jdbcTemplate.queryForList("SELECT DISTINCT vector_dims(embedding) FROM document_chunk "
				+ "WHERE document_id = ?", Integer.class, document.id())).containsExactly(768);
	}

	@Test
	void replaceAll_reemplazaSinDuplicados() {
		adapter.replaceAll(document.id(), List.of(chunk(0, 1, "viejo 0"), chunk(1, 1, "viejo 1"), chunk(2, 1, "viejo 2")));

		adapter.replaceAll(document.id(), List.of(chunk(0, 1, "nuevo 0"), chunk(1, 1, "nuevo 1")));

		assertThat(countChunks()).isEqualTo(2);
		assertThat(adapter.findByDocument(companyA, document.id(), PageQuery.of(0, 10)).content())
				.extracting(DocumentChunk::content).containsExactly("nuevo 0", "nuevo 1");
	}

	@Test
	void findByDocument_deOtraEmpresa_devuelveVacio() {
		adapter.replaceAll(document.id(), List.of(chunk(0, 1, "texto")));

		assertThat(adapter.findByDocument(companyB, document.id(), PageQuery.of(0, 10)).content()).isEmpty();
	}

	@Test
	void eliminarElDocumento_borraSusChunksEnCascada() {
		adapter.replaceAll(document.id(), List.of(chunk(0, 1, "texto"), chunk(1, 1, "más texto")));

		documentRepository.delete(document.id(), companyA);

		assertThat(countChunks()).isZero();
	}

	@Test
	void searchSimilar_soloDevuelveChunksDeLaEmpresaDeDocumentosCompleted() {
		Document completedA = completed(companyA);
		Document completedB = completed(companyB);
		adapter.replaceAll(completedA.id(), List.of(chunkOf(completedA, 0, "de A")));
		adapter.replaceAll(completedB.id(), List.of(chunkOf(completedB, 0, "de B")));
		// "document" queda en PENDING con chunks residuales; el otro, en FAILED.
		adapter.replaceAll(document.id(), List.of(chunk(0, 1, "pendiente")));
		Document failed = completed(companyA);
		adapter.replaceAll(failed.id(), List.of(chunkOf(failed, 0, "fallido")));
		jdbcTemplate.update("UPDATE document SET status = 'FAILED' WHERE id = ?", failed.id());

		List<ScoredChunk> matches = adapter.searchSimilar(companyA, vector(), 10);

		assertThat(matches).extracting(ScoredChunk::content).containsExactly("de A");
		ScoredChunk match = matches.get(0);
		assertThat(match.documentId()).isEqualTo(completedA.id());
		assertThat(match.filename()).isEqualTo("Balance.pdf");
		assertThat(match.pageNumber()).isEqualTo(1);
		assertThat(match.score()).isCloseTo(1.0, within(1e-5));
	}

	@Test
	void searchSimilar_ordenaPorSimilitudYRespetaTopK() {
		Document completed = completed(companyA);
		float[] opposite = vector();
		for (int i = 0; i < opposite.length; i++) {
			opposite[i] = -opposite[i];
		}
		adapter.replaceAll(completed.id(), List.of(
				DocumentChunk.create(completed, 0, "opuesto", 1, 5, opposite, NOW), chunkOf(completed, 1, "igual")));

		assertThat(adapter.searchSimilar(companyA, vector(), 10)).extracting(ScoredChunk::content)
				.containsExactly("igual", "opuesto");
		assertThat(adapter.searchSimilar(companyA, vector(), 1)).extracting(ScoredChunk::content)
				.containsExactly("igual");
	}

	/** Documento COMPLETED con un archivo distinto en cada llamada (el hash es único por empresa). */
	private Document completed(UUID companyId) {
		Document saved = documentRepository.save(document(companyId, insertUser(companyId)));
		jdbcTemplate.update("UPDATE document SET status = 'COMPLETED' WHERE id = ?", saved.id());
		return saved;
	}

	private static DocumentChunk chunkOf(Document owner, int index, String content) {
		return DocumentChunk.create(owner, index, content, 1, 5, vector(), NOW);
	}

	private Integer countChunks() {
		return jdbcTemplate.queryForObject("SELECT count(*) FROM document_chunk WHERE document_id = ?", Integer.class,
				document.id());
	}

	private DocumentChunk chunk(int index, Integer page, String content) {
		return DocumentChunk.create(document, index, content, page, 5, vector(), NOW);
	}

	private static float[] vector() {
		float[] vector = new float[768];
		for (int i = 0; i < vector.length; i++) {
			vector[i] = i / 1000f;
		}
		return vector;
	}

	private static Document document(UUID companyId, UUID userId) {
		UUID id = Document.newId();
		DocumentFilename filename = DocumentFilename.sanitize("Balance.pdf");
		return Document.create(id, companyId, userId, filename, FileType.PDF, FileType.PDF.mimeType(), 1234,
				(id.toString().replace("-", "") + "a".repeat(64)).substring(0, 64), companyId + "/" + id + ".pdf", NOW);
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
