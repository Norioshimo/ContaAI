package xyz.orioportfolio.contaai.modules.chat.presentation;

import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import xyz.orioportfolio.contaai.modules.chat.application.command.AskQuestionCommand;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.AskQuestionUseCase;
import xyz.orioportfolio.contaai.modules.chat.presentation.dto.AnswerResponse;
import xyz.orioportfolio.contaai.modules.chat.presentation.dto.AskQuestionRequest;
import xyz.orioportfolio.contaai.shared.security.RoleExpressions;
import xyz.orioportfolio.contaai.shared.security.TenantContext;

/** Preguntas sobre los documentos de la empresa propia. El companyId sale siempre del JWT. */
@RestController
@RequestMapping("/api/v1/questions")
@Tag(name = "Preguntas", description = "Preguntas en lenguaje natural sobre los documentos de la empresa")
public class QuestionController {

	private final AskQuestionUseCase askQuestion;
	private final TenantContext tenantContext;

	public QuestionController(AskQuestionUseCase askQuestion, TenantContext tenantContext) {
		this.askQuestion = askQuestion;
		this.tenantContext = tenantContext;
	}

	@PostMapping
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Responder una pregunta con las fuentes que la respaldan; no se guarda")
	public AnswerResponse ask(@Valid @RequestBody AskQuestionRequest request) {
		UUID companyId = tenantContext.requireCompanyId();
		return AnswerResponse.from(askQuestion.execute(new AskQuestionCommand(companyId, request.question())));
	}
}
