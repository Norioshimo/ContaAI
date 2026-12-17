package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentStats;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;

/** Cantidad de documentos de la empresa por estado. */
@Service
public class GetDocumentStatsUseCase {

	private final DocumentRepository documentRepository;

	public GetDocumentStatsUseCase(DocumentRepository documentRepository) {
		this.documentRepository = documentRepository;
	}

	@Transactional(readOnly = true)
	public DocumentStats execute(UUID companyId) {
		Map<DocumentStatus, Long> counts = documentRepository.countByStatus(companyId);
		long completed = counts.getOrDefault(DocumentStatus.COMPLETED, 0L);
		long inProgress = counts.getOrDefault(DocumentStatus.PENDING, 0L)
				+ counts.getOrDefault(DocumentStatus.PROCESSING, 0L);
		long failed = counts.getOrDefault(DocumentStatus.FAILED, 0L);
		return new DocumentStats(completed + inProgress + failed, completed, inProgress, failed);
	}
}
