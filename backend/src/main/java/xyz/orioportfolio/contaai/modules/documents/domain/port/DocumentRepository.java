package xyz.orioportfolio.contaai.modules.documents.domain.port;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

/** Todas las búsquedas y bajas van acotadas a una empresa: un documento de otra empresa no existe. */
public interface DocumentRepository {

	Document save(Document document);

	/** Documento de la empresa indicada; vacío si no existe o es de otra empresa. */
	Optional<Document> findByIdAndCompanyId(UUID id, UUID companyId);

	/** Documento de la empresa con ese contenido (mismo SHA-256), si ya fue cargado. */
	Optional<Document> findByChecksum(UUID companyId, String checksumSha256);

	/**
	 * Página de documentos de la empresa, del más reciente al más antiguo. {@code status} y {@code q}
	 * (texto dentro del nombre, sin distinguir mayúsculas) se aplican solo si vienen informados.
	 */
	PageResult<Document> search(UUID companyId, DocumentStatus status, String q, PageQuery page);

	/** Cantidad de documentos de la empresa en cada estado; los estados sin documentos no aparecen. */
	Map<DocumentStatus, Long> countByStatus(UUID companyId);

	/** Borra el documento de la empresa; no hace nada si no existe o es de otra empresa. */
	void delete(UUID id, UUID companyId);

	/**
	 * Reclama el documento PENDING más antiguo de cualquier empresa: lo deja en PROCESSING, suma un intento y
	 * anota cuándo empezó, en una sola operación atómica. Dos procesos a la vez nunca reclaman el mismo documento.
	 * Vacío si no hay documentos pendientes.
	 */
	Optional<Document> claimNextPending();

	/** Documentos en PROCESSING desde antes de {@code olderThan} (procesos interrumpidos). */
	List<Document> findStaleProcessing(Instant olderThan);

	/** Documento por id sin filtrar por empresa: solo para el proceso en segundo plano, nunca para la API. */
	Optional<Document> findById(UUID id);
}
