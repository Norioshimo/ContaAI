package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import java.util.List;

import org.springframework.stereotype.Service;

import xyz.orioportfolio.contaai.modules.chat.application.command.AskQuestionCommand;
import xyz.orioportfolio.contaai.modules.chat.application.result.AnswerResult;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.AssistantUnavailableException;
import xyz.orioportfolio.contaai.modules.chat.domain.model.ContextFragment;
import xyz.orioportfolio.contaai.modules.chat.domain.model.GroundedAnswer;
import xyz.orioportfolio.contaai.modules.chat.domain.port.AnswerGenerator;
import xyz.orioportfolio.contaai.modules.chat.domain.port.RetrievalPolicy;
import xyz.orioportfolio.contaai.modules.documents.application.query.SearchChunksQuery;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.SearchDocumentChunksUseCase;
import xyz.orioportfolio.contaai.shared.exception.ServiceUnavailableException;

/**
 * Responde una pregunta usando solo los documentos de la empresa. Sin fragmentos suficientemente parecidos no se
 * llama al modelo. No guarda nada: cada pregunta es independiente.
 * <p>
 * No es transaccional, para no retener una conexión mientras responde el modelo.
 */
@Service
public class AskQuestionUseCase {

	private final SearchDocumentChunksUseCase searchDocumentChunks;
	private final AnswerGenerator answerGenerator;
	private final RetrievalPolicy retrievalPolicy;

	public AskQuestionUseCase(SearchDocumentChunksUseCase searchDocumentChunks, AnswerGenerator answerGenerator,
			RetrievalPolicy retrievalPolicy) {
		this.searchDocumentChunks = searchDocumentChunks;
		this.answerGenerator = answerGenerator;
		this.retrievalPolicy = retrievalPolicy;
	}

	public AnswerResult execute(AskQuestionCommand command) {
		List<ContextFragment> context = retrieve(command);
		if (context.isEmpty()) {
			return AnswerResult.from(GroundedAnswer.noContext());
		}
		String rawText = answerGenerator.generate(command.question(), context, command.model());
		return AnswerResult.from(GroundedAnswer.fromModel(rawText, context));
	}

	/** Si la búsqueda no puede generar el embedding, para quien pregunta el asistente no está disponible. */
	private List<ContextFragment> retrieve(AskQuestionCommand command) {
		try {
			return searchDocumentChunks
					.execute(new SearchChunksQuery(command.companyId(), command.question(), retrievalPolicy.topK(),
							retrievalPolicy.minScore()))
					.stream()
					.map(match -> new ContextFragment(match.chunkId(), match.documentId(), match.filename(),
							match.pageNumber(), match.content(), match.score()))
					.toList();
		}
		catch (ServiceUnavailableException ex) {
			throw new AssistantUnavailableException(ex);
		}
	}
}
