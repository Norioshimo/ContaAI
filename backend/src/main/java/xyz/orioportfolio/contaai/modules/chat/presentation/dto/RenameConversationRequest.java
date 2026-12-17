package xyz.orioportfolio.contaai.modules.chat.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameConversationRequest(
		@NotBlank(message = "El título es obligatorio.")
		@Size(max = 120, message = "El título no puede superar los 120 caracteres.")
		String title) {
}
