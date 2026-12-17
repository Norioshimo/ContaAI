package xyz.orioportfolio.contaai.modules.chat.presentation;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.ListAnswerModelsUseCase;
import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModelOption;
import xyz.orioportfolio.contaai.shared.security.RoleExpressions;

@RestController
@RequestMapping("/api/v1/chat/models")
@Tag(name = "Modelos del asistente", description = "Modelos que se pueden elegir al preguntar")
public class ChatModelController {

	private final ListAnswerModelsUseCase listModels;

	public ChatModelController(ListAnswerModelsUseCase listModels) {
		this.listModels = listModels;
	}

	@GetMapping
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Listar los modelos disponibles y cuál es el predeterminado")
	public List<AnswerModelOption> list() {
		return listModels.execute();
	}
}
