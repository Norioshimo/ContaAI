package xyz.orioportfolio.contaai.modules.documents.presentation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import xyz.orioportfolio.contaai.modules.documents.application.command.DeleteDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.application.command.ReprocessDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.application.command.UploadDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.application.query.GetDocumentQuery;
import xyz.orioportfolio.contaai.modules.documents.application.query.ListDocumentChunksQuery;
import xyz.orioportfolio.contaai.modules.documents.application.query.ListDocumentsQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentChunkResult;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentContent;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.DeleteDocumentUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.DownloadDocumentUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.GetDocumentByIdUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.ListDocumentChunksUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.ListDocumentsUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.ReprocessDocumentUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.UploadDocumentUseCase;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentNotFailedException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentNotFoundException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.FileContentMismatchException;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.SecurityConfig;
import xyz.orioportfolio.contaai.shared.security.TenantContext;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@WebMvcTest(DocumentController.class)
@ActiveProfiles("test")
@Import({ SecurityConfig.class, CurrentUserProvider.class, TenantContext.class })
class DocumentControllerTest {

	private static final UUID COMPANY_ID = UUID.randomUUID();
	private static final UUID USER_ID = UUID.randomUUID();
	private static final Instant NOW = Instant.parse("2026-12-17T10:00:00Z");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UploadDocumentUseCase uploadDocument;

	@MockitoBean
	private ListDocumentsUseCase listDocuments;

	@MockitoBean
	private GetDocumentByIdUseCase getDocumentById;

	@MockitoBean
	private DownloadDocumentUseCase downloadDocument;

	@MockitoBean
	private DeleteDocumentUseCase deleteDocument;

	@MockitoBean
	private ReprocessDocumentUseCase reprocessDocument;

	@MockitoBean
	private ListDocumentChunksUseCase listDocumentChunks;

	@Test
	void upload_manager_responde201ConElDocumentoPendiente() throws Exception {
		DocumentResult result = result("Políticas IVA.pdf");
		when(uploadDocument.execute(any())).thenReturn(result);

		mockMvc.perform(multipart("/api/v1/documents").file(pdf("Políticas IVA.pdf")).with(as("MANAGER")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(result.id().toString()))
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.fileType").value("PDF"))
				.andExpect(jsonPath("$.uploadedBy.id").value(USER_ID.toString()))
				.andExpect(jsonPath("$.uploadedBy.name").value("Ana"));

		ArgumentCaptor<UploadDocumentCommand> command = ArgumentCaptor.forClass(UploadDocumentCommand.class);
		verify(uploadDocument).execute(command.capture());
		assertThat(command.getValue().companyId()).isEqualTo(COMPANY_ID);
		assertThat(command.getValue().uploadedBy()).isEqualTo(USER_ID);
		assertThat(command.getValue().filename()).isEqualTo("Políticas IVA.pdf");
		assertThat(command.getValue().size()).isEqualTo(10);
	}

	@Test
	void upload_user_responde403() throws Exception {
		mockMvc.perform(multipart("/api/v1/documents").file(pdf("a.pdf")).with(as("USER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
		verifyNoInteractions(uploadDocument);
	}

	@Test
	void upload_superAdmin_responde403TenantRequired() throws Exception {
		mockMvc.perform(multipart("/api/v1/documents").file(pdf("a.pdf")).with(superAdmin()))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("TENANT_REQUIRED"));
		verifyNoInteractions(uploadDocument);
	}

	@Test
	void upload_contenidoQueNoCoincide_responde422() throws Exception {
		when(uploadDocument.execute(any()))
				.thenThrow(new FileContentMismatchException(FileType.PDF, "application/x-msdownload"));

		mockMvc.perform(multipart("/api/v1/documents").file(pdf("factura.pdf")).with(as("ADMIN")))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("DOCUMENT_CONTENT_MISMATCH"));
	}

	/** MockMvc no aplica el límite de multipart: se simula la excepción que lanza Spring al superarlo. */
	@Test
	void upload_archivoDemasiadoGrande_responde413ContentTooLarge() throws Exception {
		when(uploadDocument.execute(any())).thenThrow(new MaxUploadSizeExceededException(20L * 1024 * 1024));

		mockMvc.perform(multipart("/api/v1/documents").file(pdf("grande.pdf")).with(as("MANAGER")))
				.andExpect(status().is(413))
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("CONTENT_TOO_LARGE"));
	}

	@Test
	void upload_sinArchivo_responde400() throws Exception {
		mockMvc.perform(multipart("/api/v1/documents").with(as("MANAGER")))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(uploadDocument);
	}

	@Test
	void list_user_pasaLosFiltrosConSuEmpresa() throws Exception {
		PageQuery page = PageQuery.of(0, 20);
		when(listDocuments.execute(any())).thenReturn(PageResult.of(List.of(result("a.pdf")), page, 1));

		mockMvc.perform(get("/api/v1/documents?status=PENDING&q=fac").with(as("USER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].filename").value("a.pdf"))
				.andExpect(jsonPath("$.totalElements").value(1));

		verify(listDocuments).execute(new ListDocumentsQuery(COMPANY_ID, "PENDING", "fac", page));
	}

	@Test
	void list_estadoInvalido_responde400() throws Exception {
		mockMvc.perform(get("/api/v1/documents?status=BORRADO").with(as("USER")))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(listDocuments);
	}

	@Test
	void get_inexistente_responde404() throws Exception {
		UUID id = UUID.randomUUID();
		when(getDocumentById.execute(new GetDocumentQuery(COMPANY_ID, id)))
				.thenThrow(new DocumentNotFoundException(id));

		mockMvc.perform(get("/api/v1/documents/{id}", id).with(as("USER")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
	}

	@Test
	void download_devuelveLosBytesConElNombreEnUtf8() throws Exception {
		UUID id = UUID.randomUUID();
		byte[] bytes = "%PDF-1.4 contenido".getBytes();
		when(downloadDocument.execute(new GetDocumentQuery(COMPANY_ID, id)))
				.thenReturn(new DocumentContent("Políticas IVA.pdf", "application/pdf", new ByteArrayInputStream(bytes)));

		mockMvc.perform(get("/api/v1/documents/{id}/download", id).with(as("USER")))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_PDF))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, allOf(startsWith("attachment;"),
						containsString("filename*=UTF-8''Pol%C3%ADticas%20IVA.pdf"))))
				.andExpect(content().bytes(bytes));
	}

	@Test
	void delete_manager_responde204() throws Exception {
		UUID id = UUID.randomUUID();

		mockMvc.perform(delete("/api/v1/documents/{id}", id).with(as("MANAGER")))
				.andExpect(status().isNoContent());

		verify(deleteDocument).execute(new DeleteDocumentCommand(COMPANY_ID, id));
	}

	@Test
	void delete_user_responde403() throws Exception {
		mockMvc.perform(delete("/api/v1/documents/{id}", UUID.randomUUID()).with(as("USER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
		verifyNoInteractions(deleteDocument);
	}

	@Test
	void reprocess_manager_responde202ConElDocumentoPendiente() throws Exception {
		UUID id = UUID.randomUUID();
		when(reprocessDocument.execute(new ReprocessDocumentCommand(COMPANY_ID, id))).thenReturn(result("a.pdf"));

		mockMvc.perform(post("/api/v1/documents/{id}/reprocess", id).with(as("MANAGER")))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.status").value("PENDING"));
	}

	@Test
	void reprocess_noFallido_responde409() throws Exception {
		UUID id = UUID.randomUUID();
		when(reprocessDocument.execute(any())).thenThrow(new DocumentNotFailedException(id));

		mockMvc.perform(post("/api/v1/documents/{id}/reprocess", id).with(as("ADMIN")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FAILED"));
	}

	@Test
	void reprocess_user_responde403() throws Exception {
		mockMvc.perform(post("/api/v1/documents/{id}/reprocess", UUID.randomUUID()).with(as("USER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
		verifyNoInteractions(reprocessDocument);
	}

	@Test
	void chunks_user_devuelveLaPaginaDeChunks() throws Exception {
		UUID id = UUID.randomUUID();
		PageQuery page = PageQuery.of(1, 5);
		DocumentChunkResult chunk = new DocumentChunkResult(UUID.randomUUID(), 5, 2, 120, "Texto del chunk");
		when(listDocumentChunks.execute(new ListDocumentChunksQuery(COMPANY_ID, id, page)))
				.thenReturn(PageResult.of(List.of(chunk), page, 6));

		mockMvc.perform(get("/api/v1/documents/{id}/chunks?page=1&size=5", id).with(as("USER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(chunk.id().toString()))
				.andExpect(jsonPath("$.content[0].chunkIndex").value(5))
				.andExpect(jsonPath("$.content[0].pageNumber").value(2))
				.andExpect(jsonPath("$.content[0].tokenCount").value(120))
				.andExpect(jsonPath("$.content[0].content").value("Texto del chunk"))
				.andExpect(jsonPath("$.content[0].embedding").doesNotExist())
				.andExpect(jsonPath("$.totalElements").value(6))
				.andExpect(jsonPath("$.totalPages").value(2));
	}

	@Test
	void chunks_documentoDeOtraEmpresa_responde404() throws Exception {
		UUID id = UUID.randomUUID();
		when(listDocumentChunks.execute(any())).thenThrow(new DocumentNotFoundException(id));

		mockMvc.perform(get("/api/v1/documents/{id}/chunks", id).with(as("USER")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
	}

	private static MockMultipartFile pdf(String filename) {
		return new MockMultipartFile("file", filename, "application/pdf", "%PDF-1.4 x".getBytes());
	}

	private static DocumentResult result(String filename) {
		return new DocumentResult(UUID.randomUUID(), filename, "PDF", 10, "PENDING", null, null, 0, USER_ID, "Ana",
				NOW, null);
	}

	/** jwt() no pasa por el JwtAuthenticationConverter de la app: la autoridad ROLE_ se pone a mano. */
	private static JwtRequestPostProcessor as(String role) {
		return jwt().jwt(jwt -> jwt.subject(USER_ID.toString()).claim("role", role)
				.claim("cid", COMPANY_ID.toString()))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private static JwtRequestPostProcessor superAdmin() {
		return jwt().jwt(jwt -> jwt.subject(UUID.randomUUID().toString()).claim("role", "SUPER_ADMIN"))
				.authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
	}
}
