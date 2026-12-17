package xyz.orioportfolio.contaai.modules.documents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

import xyz.orioportfolio.contaai.ApiTestSupport;
import xyz.orioportfolio.contaai.ApiTestSupport.SeededUser;
import xyz.orioportfolio.contaai.TestcontainersConfig;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.ProcessNextDocumentUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.RecoverStaleDocumentsUseCase;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.EmbeddingGenerator;
import xyz.orioportfolio.contaai.modules.documents.domain.port.ProcessingPolicy;
import xyz.orioportfolio.contaai.modules.documents.infrastructure.tokens.JtokkitTokenCounter;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;

/**
 * Criterios de aceptación de SPEC 05 contra la aplicación completa y PostgreSQL con pgvector. Gemini se reemplaza
 * por un {@link EmbeddingGenerator} falso con vectores deterministas; el scheduler está apagado y las pruebas
 * invocan los casos de uso como lo haría él.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({ TestcontainersConfig.class, DocumentProcessingIntegrationTest.FakeEmbeddings.class })
class DocumentProcessingIntegrationTest {

	private static final String FAKE_API_KEY = "AIzaSyFakeKeyForTests0123456789abcdefg";

	/** Si tiene una excepción, el generador falso la lanza (simula Gemini rechazando la API key). */
	static final AtomicReference<RuntimeException> EMBEDDING_FAILURE = new AtomicReference<>();

	@TestConfiguration(proxyBeanMethods = false)
	static class FakeEmbeddings {

		@Bean
		@Primary
		EmbeddingGenerator fakeEmbeddingGenerator() {
			return (texts, purpose) -> {
				RuntimeException failure = EMBEDDING_FAILURE.get();
				if (failure != null) {
					throw failure;
				}
				return texts.stream().map(DocumentProcessingIntegrationTest::vectorOf).toList();
			};
		}
	}

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PasswordHasher passwordHasher;

	@Autowired
	private ProcessNextDocumentUseCase processNextDocument;

	@Autowired
	private RecoverStaleDocumentsUseCase recoverStaleDocuments;

	@Autowired
	private DocumentRepository documentRepository;

	@Autowired
	private ProcessingPolicy policy;

	private ApiTestSupport api;
	private SeededUser managerA;
	private SeededUser userA;
	private SeededUser managerB;

	@BeforeEach
	void setUp() {
		EMBEDDING_FAILURE.set(null);
		drainQueue();
		api = new ApiTestSupport(mockMvc, jdbcTemplate, passwordHasher);
		UUID companyA = api.insertCompany();
		managerA = api.insertUser(companyA, "MANAGER");
		userA = api.insertUser(companyA, "USER");
		managerB = api.insertUser(api.insertCompany(), "MANAGER");
	}

	@AfterEach
	void tearDown() {
		EMBEDDING_FAILURE.set(null);
	}

	@Test
	void pdfDeVariasPaginas_terminaCompletedConChunksPorPagina() throws Exception {
		String id = upload(managerA, "Politicas.pdf", resource("docs/tres-paginas.pdf"));

		runCycle();

		assertThat(statusOf(id)).isEqualTo("COMPLETED");
		List<Map<String, Object>> chunks = chunksOf(id);
		assertThat(chunks).isNotEmpty();
		assertThat(chunks).extracting(c -> (Integer) c.get("page_number")).allSatisfy(page ->
				assertThat(page).isBetween(1, 3));
		assertThat(chunks).extracting(c -> (Integer) c.get("page_number")).contains(1, 2, 3);
		assertThat(totalChunks(id)).isEqualTo(chunks.size());
		assertThat(jdbcTemplate.queryForList("SELECT DISTINCT vector_dims(embedding) FROM document_chunk "
				+ "WHERE document_id = ?::uuid", Integer.class, id)).containsExactly(768);
		assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM document_chunk c JOIN document d "
				+ "ON d.id = c.document_id WHERE c.document_id = ?::uuid AND c.company_id <> d.company_id",
				Integer.class, id)).isZero();
		assertThat(jdbcTemplate.queryForObject("SELECT company_id FROM document_chunk WHERE document_id = ?::uuid "
				+ "LIMIT 1", UUID.class, id)).isEqualTo(managerA.companyId());
	}

	@Test
	void docxYTxt_tienenChunksSinNumeroDePagina() throws Exception {
		String docx = upload(managerA, "Contrato.docx", DocumentSamples.docx());
		String txt = upload(managerA, "Notas.txt", DocumentSamples.txt("Primer párrafo.\n\nSegundo párrafo."));

		runCycle();

		for (String id : List.of(docx, txt)) {
			assertThat(statusOf(id)).isEqualTo("COMPLETED");
			assertThat(chunksOf(id)).isNotEmpty().allSatisfy(chunk -> assertThat(chunk.get("page_number")).isNull());
		}
	}

	@Test
	void ningunChunkSuperaElTamanoYLosConsecutivosSeSolapan() throws Exception {
		String paragraph = "El impuesto al valor agregado grava la venta de bienes y la prestación de servicios. ";
		String text = IntStream.range(0, 120).mapToObj(i -> "Párrafo " + i + ". " + paragraph.repeat(1 + i % 4))
				.collect(Collectors.joining("\n\n"));
		String id = upload(managerA, "Largo.txt", text.getBytes(StandardCharsets.UTF_8));

		runCycle();

		JtokkitTokenCounter jtokkit = new JtokkitTokenCounter();
		List<Map<String, Object>> chunks = chunksOf(id);
		assertThat(chunks).hasSizeGreaterThan(3);
		assertThat(chunks).allSatisfy(chunk -> assertThat(jtokkit.count((String) chunk.get("content")))
				.isLessThanOrEqualTo(policy.chunkSizeTokens()));
		for (int i = 1; i < chunks.size(); i++) {
			String previous = (String) chunks.get(i - 1).get("content");
			String next = (String) chunks.get(i).get("content");
			String firstWords = String.join(" ", List.of(next.split("\\s+")).subList(0, 3));
			assertThat(previous).as("solapamiento del chunk %d", i).contains(firstWords);
		}
	}

	@Test
	void pdfSinTexto_terminaFailedConElMensajeDeTextoNoExtraible() throws Exception {
		String id = upload(managerA, "Escaneado.pdf", resource("docs/sin-texto.pdf"));

		runCycle();

		assertThat(statusOf(id)).isEqualTo("FAILED");
		assertThat(errorOf(id)).isEqualTo("El documento no contiene texto extraíble (puede ser un PDF escaneado)");
	}

	@Test
	void apiKeyInvalida_terminaFailedTrasLosIntentosSinLaKeyEnElError() throws Exception {
		EMBEDDING_FAILURE.set(new IllegalStateException("400 INVALID_ARGUMENT: API key not valid (" + FAKE_API_KEY
				+ "). Please pass a valid API key."));
		String id = upload(managerA, "Balance.txt", DocumentSamples.txt("Balance general " + UUID.randomUUID()));

		runCycle();

		assertThat(statusOf(id)).isEqualTo("FAILED");
		assertThat(jdbcTemplate.queryForObject("SELECT attempts FROM document WHERE id = ?::uuid", Integer.class, id))
				.isEqualTo(policy.maxAttempts());
		assertThat(errorOf(id)).contains("API key not valid").doesNotContain(FAKE_API_KEY);
	}

	@Test
	void documentoColgadoEnProcessingHace20Min_seVuelveAProcesar() throws Exception {
		String id = upload(managerA, "Colgado.txt", DocumentSamples.txt("Texto colgado " + UUID.randomUUID()));
		jdbcTemplate.update("UPDATE document SET status = 'PROCESSING', attempts = 1, "
				+ "processing_started_at = now() - interval '20 minutes' WHERE id = ?::uuid", id);

		runCycle();

		assertThat(statusOf(id)).isEqualTo("COMPLETED");
		assertThat(chunksOf(id)).isNotEmpty();
	}

	@Test
	void dosReclamosConcurrentes_nuncaTomanElMismoDocumento() throws Exception {
		List<String> ids = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			ids.add(upload(managerA, "doc" + i + ".txt", DocumentSamples.txt("Documento " + i + " " + UUID.randomUUID())));
		}
		CountDownLatch start = new CountDownLatch(1);
		Callable<List<UUID>> claimer = () -> {
			start.await();
			List<UUID> claimed = new ArrayList<>();
			for (var doc = documentRepository.claimNextPending(); doc.isPresent(); doc = documentRepository.claimNextPending()) {
				claimed.add(doc.get().id());
			}
			return claimed;
		};
		ExecutorService pool = Executors.newFixedThreadPool(2);
		try {
			Future<List<UUID>> first = pool.submit(claimer);
			Future<List<UUID>> second = pool.submit(claimer);
			start.countDown();
			List<UUID> all = new ArrayList<>(first.get());
			all.addAll(second.get());

			assertThat(all).doesNotHaveDuplicates();
			assertThat(all).extracting(UUID::toString).containsExactlyInAnyOrderElementsOf(ids);
			assertThat(Collections.frequency(ids.stream().map(this::attemptsOf).toList(), 1)).isEqualTo(ids.size());
		}
		finally {
			pool.shutdownNow();
		}
	}

	@Test
	void reprocess_completadoResponde409_yFallidoResponde202YTerminaCompletedSinDuplicados() throws Exception {
		String id = upload(managerA, "Reproceso.pdf", resource("docs/tres-paginas.pdf"));
		runCycle();
		int chunksBefore = chunksOf(id).size();

		mockMvc.perform(post("/api/v1/documents/{id}/reprocess", id).header(HttpHeaders.AUTHORIZATION, api.bearerOf(managerA)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FAILED"));

		jdbcTemplate.update("UPDATE document SET status = 'FAILED', error_message = 'error' WHERE id = ?::uuid", id);
		mockMvc.perform(post("/api/v1/documents/{id}/reprocess", id).header(HttpHeaders.AUTHORIZATION, api.bearerOf(managerA)))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.attempts").value(0));

		runCycle();

		assertThat(statusOf(id)).isEqualTo("COMPLETED");
		assertThat(chunksOf(id)).hasSize(chunksBefore);
		assertThat(totalChunks(id)).isEqualTo(chunksBefore);
		assertThat(jdbcTemplate.queryForObject("SELECT count(DISTINCT chunk_index) FROM document_chunk "
				+ "WHERE document_id = ?::uuid", Integer.class, id)).isEqualTo(chunksBefore);
	}

	@Test
	void chunks_soloLosVeLaEmpresaDelDocumento() throws Exception {
		String id = upload(managerA, "Chunks.pdf", resource("docs/tres-paginas.pdf"));
		runCycle();

		mockMvc.perform(get("/api/v1/documents/{id}/chunks", id).header(HttpHeaders.AUTHORIZATION, api.bearerOf(userA)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].chunkIndex").value(0))
				.andExpect(jsonPath("$.content[0].pageNumber").value(1))
				.andExpect(jsonPath("$.totalElements").value(totalChunks(id)));

		mockMvc.perform(get("/api/v1/documents/{id}/chunks", id).header(HttpHeaders.AUTHORIZATION, api.bearerOf(managerB)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
	}

	@Test
	void eliminarElDocumento_borraSusChunks() throws Exception {
		String id = upload(managerA, "Borrar.pdf", resource("docs/tres-paginas.pdf"));
		runCycle();
		assertThat(chunksOf(id)).isNotEmpty();

		mockMvc.perform(delete("/api/v1/documents/{id}", id).header(HttpHeaders.AUTHORIZATION, api.bearerOf(managerA)))
				.andExpect(status().isNoContent());

		assertThat(chunksOf(id)).isEmpty();
	}

	/** Una vuelta del scheduler: recupera los colgados y procesa hasta que no queden PENDING. */
	private void runCycle() {
		recoverStaleDocuments.execute();
		while (processNextDocument.execute()) {
			// siguiente
		}
	}

	/** Deja sin pendientes la base compartida con otras pruebas, para que cada prueba procese solo lo suyo. */
	private void drainQueue() {
		jdbcTemplate.update("UPDATE document SET status = 'FAILED' WHERE status IN ('PENDING', 'PROCESSING')");
	}

	private String upload(SeededUser user, String filename, byte[] content) throws Exception {
		MvcResult result = mockMvc.perform(multipart("/api/v1/documents")
				.file(new MockMultipartFile("file", filename, "application/octet-stream", content))
				.header(HttpHeaders.AUTHORIZATION, api.bearerOf(user)))
				.andExpect(status().isCreated())
				.andReturn();
		return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
	}

	private String statusOf(String id) {
		return jdbcTemplate.queryForObject("SELECT status FROM document WHERE id = ?::uuid", String.class, id);
	}

	private String errorOf(String id) {
		return jdbcTemplate.queryForObject("SELECT error_message FROM document WHERE id = ?::uuid", String.class, id);
	}

	private int attemptsOf(String id) {
		return jdbcTemplate.queryForObject("SELECT attempts FROM document WHERE id = ?::uuid", Integer.class, id);
	}

	private Integer totalChunks(String id) {
		return jdbcTemplate.queryForObject("SELECT total_chunks FROM document WHERE id = ?::uuid", Integer.class, id);
	}

	private List<Map<String, Object>> chunksOf(String id) {
		return jdbcTemplate.queryForList("SELECT chunk_index, page_number, content, company_id FROM document_chunk "
				+ "WHERE document_id = ?::uuid ORDER BY chunk_index", id);
	}

	private static byte[] resource(String path) throws IOException {
		try (InputStream stream = DocumentProcessingIntegrationTest.class.getClassLoader().getResourceAsStream(path)) {
			assertThat(stream).as(path).isNotNull();
			return stream.readAllBytes();
		}
	}

	/** Vector determinista de 768 posiciones a partir del texto. */
	static float[] vectorOf(String text) {
		float[] vector = new float[768];
		int seed = text.hashCode();
		for (int i = 0; i < vector.length; i++) {
			seed = seed * 1103515245 + 12345;
			vector[i] = (seed >>> 16) / 65536f;
		}
		return vector;
	}
}
