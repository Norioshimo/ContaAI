package xyz.orioportfolio.contaai.modules.documents.presentation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import jakarta.validation.constraints.Pattern;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import xyz.orioportfolio.contaai.modules.documents.application.command.DeleteDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.application.command.ReprocessDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.application.command.UploadDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.application.query.GetDocumentQuery;
import xyz.orioportfolio.contaai.modules.documents.application.query.ListDocumentChunksQuery;
import xyz.orioportfolio.contaai.modules.documents.application.query.ListDocumentsQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentContent;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.DeleteDocumentUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.DownloadDocumentUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.GetDocumentByIdUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.ListDocumentChunksUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.ListDocumentsUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.ReprocessDocumentUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.UploadDocumentUseCase;
import xyz.orioportfolio.contaai.modules.documents.presentation.dto.DocumentChunkResponse;
import xyz.orioportfolio.contaai.modules.documents.presentation.dto.DocumentResponse;
import xyz.orioportfolio.contaai.shared.response.PageResponse;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.RoleExpressions;
import xyz.orioportfolio.contaai.shared.security.TenantContext;
import xyz.orioportfolio.contaai.shared.util.PageQuery;

/** Documentos de la empresa propia. El companyId y el usuario salen siempre del JWT. */
@RestController
@RequestMapping("/api/v1/documents")
@Tag(name = "Documentos", description = "Carga, consulta, descarga, reprocesamiento y eliminación de documentos de la empresa")
public class DocumentController {

	private final UploadDocumentUseCase uploadDocument;
	private final ListDocumentsUseCase listDocuments;
	private final GetDocumentByIdUseCase getDocumentById;
	private final DownloadDocumentUseCase downloadDocument;
	private final DeleteDocumentUseCase deleteDocument;
	private final ReprocessDocumentUseCase reprocessDocument;
	private final ListDocumentChunksUseCase listDocumentChunks;
	private final TenantContext tenantContext;
	private final CurrentUserProvider currentUserProvider;

	public DocumentController(UploadDocumentUseCase uploadDocument, ListDocumentsUseCase listDocuments,
			GetDocumentByIdUseCase getDocumentById, DownloadDocumentUseCase downloadDocument,
			DeleteDocumentUseCase deleteDocument, ReprocessDocumentUseCase reprocessDocument,
			ListDocumentChunksUseCase listDocumentChunks, TenantContext tenantContext,
			CurrentUserProvider currentUserProvider) {
		this.uploadDocument = uploadDocument;
		this.listDocuments = listDocuments;
		this.getDocumentById = getDocumentById;
		this.downloadDocument = downloadDocument;
		this.deleteDocument = deleteDocument;
		this.reprocessDocument = reprocessDocument;
		this.listDocumentChunks = listDocumentChunks;
		this.tenantContext = tenantContext;
		this.currentUserProvider = currentUserProvider;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@PreAuthorize(RoleExpressions.COMPANY_MANAGER)
	@Operation(summary = "Cargar un archivo PDF, DOCX o TXT (ADMIN, MANAGER); queda en PENDING")
	public ResponseEntity<DocumentResponse> upload(@RequestPart("file") MultipartFile file) throws IOException {
		UUID companyId = tenantContext.requireCompanyId();
		UUID userId = currentUserProvider.get().userId();
		try (InputStream content = file.getInputStream()) {
			DocumentResponse response = DocumentResponse.from(uploadDocument.execute(
					new UploadDocumentCommand(companyId, userId, file.getOriginalFilename(), file.getSize(), content)));
			return ResponseEntity.status(HttpStatus.CREATED).body(response);
		}
	}

	@GetMapping
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Listar documentos, del más reciente al más antiguo, con filtros por estado y nombre")
	public PageResponse<DocumentResponse> list(@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size,
			@RequestParam(required = false) @Pattern(regexp = "PENDING|PROCESSING|COMPLETED|FAILED") String status,
			@RequestParam(required = false) String q) {
		UUID companyId = tenantContext.requireCompanyId();
		return PageResponse.from(
				listDocuments.execute(new ListDocumentsQuery(companyId, status, q, PageQuery.of(page, size))),
				DocumentResponse::from);
	}

	@GetMapping("/{id}")
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Ver el detalle de un documento")
	public DocumentResponse get(@PathVariable UUID id) {
		UUID companyId = tenantContext.requireCompanyId();
		return DocumentResponse.from(getDocumentById.execute(new GetDocumentQuery(companyId, id)));
	}

	@GetMapping("/{id}/download")
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Descargar el archivo original de un documento")
	public ResponseEntity<InputStreamResource> download(@PathVariable UUID id) {
		UUID companyId = tenantContext.requireCompanyId();
		DocumentContent content = downloadDocument.execute(new GetDocumentQuery(companyId, id));
		ContentDisposition disposition = ContentDisposition.attachment()
				.filename(content.filename(), StandardCharsets.UTF_8)
				.build();
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(content.mimeType()))
				.header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
				.body(new InputStreamResource(content.content()));
	}

	@PostMapping("/{id}/reprocess")
	@PreAuthorize(RoleExpressions.COMPANY_MANAGER)
	@Operation(summary = "Reprocesar un documento FAILED (ADMIN, MANAGER); vuelve a PENDING con los intentos en cero")
	public ResponseEntity<DocumentResponse> reprocess(@PathVariable UUID id) {
		UUID companyId = tenantContext.requireCompanyId();
		DocumentResponse response = DocumentResponse.from(
				reprocessDocument.execute(new ReprocessDocumentCommand(companyId, id)));
		return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
	}

	@GetMapping("/{id}/chunks")
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Listar los chunks de un documento, ordenados por chunkIndex")
	public PageResponse<DocumentChunkResponse> chunks(@PathVariable UUID id,
			@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size) {
		UUID companyId = tenantContext.requireCompanyId();
		return PageResponse.from(
				listDocumentChunks.execute(new ListDocumentChunksQuery(companyId, id, PageQuery.of(page, size))),
				DocumentChunkResponse::from);
	}

	@DeleteMapping("/{id}")
	@PreAuthorize(RoleExpressions.COMPANY_MANAGER)
	@Operation(summary = "Eliminar un documento y su archivo (ADMIN, MANAGER)")
	public ResponseEntity<Void> delete(@PathVariable UUID id) {
		UUID companyId = tenantContext.requireCompanyId();
		deleteDocument.execute(new DeleteDocumentCommand(companyId, id));
		return ResponseEntity.noContent().build();
	}
}
