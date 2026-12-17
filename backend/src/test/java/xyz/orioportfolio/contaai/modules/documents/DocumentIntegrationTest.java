package xyz.orioportfolio.contaai.modules.documents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import xyz.orioportfolio.contaai.ApiTestSupport;
import xyz.orioportfolio.contaai.ApiTestSupport.SeededUser;
import xyz.orioportfolio.contaai.TestcontainersConfig;
import xyz.orioportfolio.contaai.modules.documents.infrastructure.storage.StorageProperties;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;

/** Criterios de aceptación de SPEC 04 contra la aplicación completa, PostgreSQL real y disco. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class DocumentIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PasswordHasher passwordHasher;

	@Autowired
	private StorageProperties storageProperties;

	private ApiTestSupport api;
	private UUID companyA;
	private SeededUser managerA;
	private SeededUser userA;
	private SeededUser adminB;

	@BeforeEach
	void setUp() {
		api = new ApiTestSupport(mockMvc, jdbcTemplate, passwordHasher);
		companyA = api.insertCompany();
		managerA = api.insertUser(companyA, "MANAGER");
		userA = api.insertUser(companyA, "USER");
		adminB = api.insertUser(api.insertCompany(), "ADMIN");
	}

	@Test
	void managerSubePdf_quedaPendienteYGuardadoBajoEmpresaYDocumento() throws Exception {
		byte[] pdf = DocumentSamples.pdf(UUID.randomUUID().toString());

		MvcResult result = upload(managerA, "Balance.pdf", pdf)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.filename").value("Balance.pdf"))
				.andExpect(jsonPath("$.fileType").value("PDF"))
				.andExpect(jsonPath("$.fileSize").value(pdf.length))
				.andExpect(jsonPath("$.uploadedBy.id").value(managerA.id().toString()))
				.andExpect(jsonPath("$.uploadedBy.name").exists())
				.andReturn();
		String id = idOf(result);

		assertThat(storedFile(id + ".pdf")).hasBinaryContent(pdf);
		assertThat(jdbcTemplate.queryForObject("SELECT storage_key FROM document WHERE id = ?::uuid", String.class, id))
				.isEqualTo(companyA + "/" + id + ".pdf");
	}

	@Test
	void userNoPuedeSubir_responde403() throws Exception {
		upload(userA, "a.pdf", DocumentSamples.pdf(UUID.randomUUID().toString()))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	void exeRenombradoAPdf_responde422ContentMismatch() throws Exception {
		upload(managerA, "factura.pdf", DocumentSamples.exe())
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("DOCUMENT_CONTENT_MISMATCH"));
	}

	@Test
	void extensionNoPermitidaYArchivoVacio_responden422() throws Exception {
		upload(managerA, "factura.exe", DocumentSamples.exe())
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("DOCUMENT_UNSUPPORTED_TYPE"));
		upload(managerA, "vacio.txt", new byte[0])
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("DOCUMENT_EMPTY"));
	}

	@Test
	void duplicadoEnLaMismaEmpresa_responde409_yOtraEmpresaSiPuedeSubirlo() throws Exception {
		byte[] pdf = DocumentSamples.pdf(UUID.randomUUID().toString());
		upload(managerA, "Original.pdf", pdf).andExpect(status().isCreated());

		upload(managerA, "Copia.pdf", pdf)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("DOCUMENT_ALREADY_EXISTS"))
				.andExpect(jsonPath("$.detail").value(containsString("Original.pdf")));
		upload(adminB, "Original.pdf", pdf).andExpect(status().isCreated());
	}

	@Test
	void listadoPorEstado_soloDevuelvePendientesDeLaEmpresa() throws Exception {
		String pending = idOf(upload(managerA, "Pendiente.txt", DocumentSamples.txt("p " + UUID.randomUUID()))
				.andExpect(status().isCreated()).andReturn());
		String completed = idOf(upload(managerA, "Completado.txt", DocumentSamples.txt("c " + UUID.randomUUID()))
				.andExpect(status().isCreated()).andReturn());
		jdbcTemplate.update("UPDATE document SET status = 'COMPLETED' WHERE id = ?::uuid", completed);
		upload(adminB, "DeB.txt", DocumentSamples.txt("b " + UUID.randomUUID())).andExpect(status().isCreated());

		MvcResult result = mockMvc.perform(get("/api/v1/documents?status=PENDING&size=100")
				.header(HttpHeaders.AUTHORIZATION, api.bearerOf(userA)))
				.andExpect(status().isOk())
				.andReturn();

		List<String> ids = JsonPath.read(ApiTestSupport.body(result), "$.content[*].id");
		List<String> statuses = JsonPath.read(ApiTestSupport.body(result), "$.content[*].status");
		assertThat(ids).containsExactly(pending);
		assertThat(statuses).containsOnly("PENDING");
	}

	@Test
	void descarga_devuelveLosMismosBytesConElNombreConTildes() throws Exception {
		byte[] pdf = DocumentSamples.pdf(UUID.randomUUID().toString());
		String id = idOf(upload(managerA, "Políticas IVA.pdf", pdf).andExpect(status().isCreated()).andReturn());

		MvcResult result = mockMvc.perform(get("/api/v1/documents/{id}/download", id)
				.header(HttpHeaders.AUTHORIZATION, api.bearerOf(userA)))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
						containsString("filename*=UTF-8''Pol%C3%ADticas%20IVA.pdf")))
				.andReturn();

		assertThat(DocumentSamples.sha256(result.getResponse().getContentAsByteArray()))
				.isEqualTo(DocumentSamples.sha256(pdf));
	}

	@Test
	void nombreConTraversal_noAlteraLaRutaDeAlmacenamiento() throws Exception {
		byte[] pdf = DocumentSamples.pdf(UUID.randomUUID().toString());

		MvcResult result = upload(managerA, "../../../factura.pdf", pdf)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.filename").value("factura.pdf"))
				.andReturn();

		assertThat(storedFile(idOf(result) + ".pdf")).hasBinaryContent(pdf);
	}

	@Test
	void delete_borraLaFilaYElArchivo() throws Exception {
		String id = idOf(upload(managerA, "Borrar.pdf", DocumentSamples.pdf(UUID.randomUUID().toString()))
				.andExpect(status().isCreated()).andReturn());
		assertThat(storedFile(id + ".pdf")).exists();

		mockMvc.perform(delete("/api/v1/documents/{id}", id).header(HttpHeaders.AUTHORIZATION, api.bearerOf(managerA)))
				.andExpect(status().isNoContent());

		assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM document WHERE id = ?::uuid", Long.class, id))
				.isZero();
		assertThat(storedFile(id + ".pdf")).doesNotExist();
		mockMvc.perform(get("/api/v1/documents/{id}", id).header(HttpHeaders.AUTHORIZATION, api.bearerOf(managerA)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
	}

	@Test
	void delete_enProcesamiento_responde409() throws Exception {
		String id = idOf(upload(managerA, "Procesando.txt", DocumentSamples.txt("x " + UUID.randomUUID()))
				.andExpect(status().isCreated()).andReturn());
		jdbcTemplate.update("UPDATE document SET status = 'PROCESSING' WHERE id = ?::uuid", id);

		mockMvc.perform(delete("/api/v1/documents/{id}", id).header(HttpHeaders.AUTHORIZATION, api.bearerOf(managerA)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("DOCUMENT_PROCESSING"));
		assertThat(storedFile(id + ".txt")).exists();
	}

	private ResultActions upload(SeededUser user, String filename, byte[] content) throws Exception {
		return mockMvc.perform(multipart("/api/v1/documents")
				.file(new MockMultipartFile("file", filename, "application/octet-stream", content))
				.header(HttpHeaders.AUTHORIZATION, api.bearerOf(user)));
	}

	private Path storedFile(String name) {
		return Paths.get(storageProperties.localPath()).toAbsolutePath().normalize()
				.resolve(companyA.toString()).resolve(name);
	}

	private static String idOf(MvcResult result) throws Exception {
		return JsonPath.read(ApiTestSupport.body(result), "$.id");
	}
}
