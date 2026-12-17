package xyz.orioportfolio.contaai.modules.documents.domain.port;

/** Cuenta los tokens de un texto; se usa para dimensionar los chunks. */
public interface TokenCounter {

	int count(String text);
}
