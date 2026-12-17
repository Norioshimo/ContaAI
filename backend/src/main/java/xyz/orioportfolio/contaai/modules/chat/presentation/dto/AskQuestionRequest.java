package xyz.orioportfolio.contaai.modules.chat.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AskQuestionRequest(
		@NotBlank(message = "La pregunta es obligatoria.")
		@Size(max = 2000, message = "La pregunta no puede superar los 2000 caracteres.")
		String question) {
}
