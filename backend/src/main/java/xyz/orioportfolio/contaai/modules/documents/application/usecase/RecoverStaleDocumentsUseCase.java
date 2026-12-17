package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.ProcessingPolicy;

/**
 * Recupera los documentos que quedaron en PROCESSING más de {@code staleAfter} (p. ej. el backend se reinició a
 * mitad del proceso): cuenta el intento como fallido, así vuelven a PENDING o, sin intentos, quedan en FAILED.
 */
@Service
public class RecoverStaleDocumentsUseCase {

	private static final Logger log = LoggerFactory.getLogger(RecoverStaleDocumentsUseCase.class);

	private final DocumentRepository documentRepository;
	private final ProcessingPolicy policy;
	private final Clock clock;

	public RecoverStaleDocumentsUseCase(DocumentRepository documentRepository, ProcessingPolicy policy, Clock clock) {
		this.documentRepository = documentRepository;
		this.policy = policy;
		this.clock = clock;
	}

	/** Devuelve cuántos documentos recuperó. */
	@Transactional
	public int execute() {
		Instant now = clock.instant();
		List<Document> stale = documentRepository.findStaleProcessing(now.minus(policy.staleAfter()));
		String message = "El procesamiento se interrumpió: el documento estuvo más de "
				+ policy.staleAfter().toMinutes() + " min en PROCESSING.";
		for (Document document : stale) {
			document.fail(message, policy.maxAttempts(), now);
			documentRepository.save(document);
			log.warn("Documento {} colgado en PROCESSING desde {}: queda en {}", document.id(),
					document.processingStartedAt(), document.status());
		}
		return stale.size();
	}
}
