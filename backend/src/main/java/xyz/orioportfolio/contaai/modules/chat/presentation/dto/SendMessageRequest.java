package xyz.orioportfolio.contaai.modules.chat.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModel;

public record SendMessageRequest(
		@NotBlank(message = "La pregunta es obligatoria.")
		@Size(max = 2000, message = "La pregunta no puede superar los 2000 caracteres.")
		String question,
		@Pattern(regexp = "FAST|ADVANCED", message = "El modelo elegido no está disponible.")
		String model) {

	/** Nulo si no se eligió: se usa el predeterminado. */
	public AnswerModel answerModel() {
		return model == null ? null : AnswerModel.valueOf(model);
	}
}
