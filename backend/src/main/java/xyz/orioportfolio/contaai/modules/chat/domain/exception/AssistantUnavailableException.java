package xyz.orioportfolio.contaai.modules.chat.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.ServiceUnavailableException;

public class AssistantUnavailableException extends ServiceUnavailableException {

	public static final String CODE = "ASSISTANT_UNAVAILABLE";

	public AssistantUnavailableException(Throwable cause) {
		super(CODE, "El asistente no está disponible en este momento. Intentá de nuevo.", cause);
	}
}
