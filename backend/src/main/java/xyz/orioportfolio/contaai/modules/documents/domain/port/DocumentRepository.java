package xyz.orioportfolio.contaai.modules.documents.domain.port;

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

	/** Borra el documento de la empresa; no hace nada si no existe o es de otra empresa. */
	void delete(UUID id, UUID companyId);
}
