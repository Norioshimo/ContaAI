package xyz.orioportfolio.contaai.modules.documents.presentation.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import xyz.orioportfolio.contaai.modules.documents.application.usecase.ProcessNextDocumentUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.RecoverStaleDocumentsUseCase;

/**
 * Adaptador de entrada del procesamiento, como un controller: cada PROCESSING_POLL_MS (contados desde que termina
 * la vuelta anterior) recupera los documentos colgados y procesa los PENDING de a uno hasta que no quede ninguno.
 * Se puede apagar con {@code app.processing.scheduler.enabled=false} (lo hacen las pruebas).
 */
@Component
@ConditionalOnProperty(name = "app.processing.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class DocumentProcessingScheduler {

	private static final Logger log = LoggerFactory.getLogger(DocumentProcessingScheduler.class);

	private final RecoverStaleDocumentsUseCase recoverStaleDocuments;
	private final ProcessNextDocumentUseCase processNextDocument;

	public DocumentProcessingScheduler(RecoverStaleDocumentsUseCase recoverStaleDocuments,
			ProcessNextDocumentUseCase processNextDocument) {
		this.recoverStaleDocuments = recoverStaleDocuments;
		this.processNextDocument = processNextDocument;
	}

	@Scheduled(fixedDelayString = "${PROCESSING_POLL_MS:5000}")
	public void run() {
		try {
			recoverStaleDocuments.execute();
			while (processNextDocument.execute()) {
				// sigue con el siguiente PENDING
			}
		}
		catch (RuntimeException ex) {
			log.error("Falló la vuelta de procesamiento de documentos: {}", ex.getMessage());
		}
	}
}
