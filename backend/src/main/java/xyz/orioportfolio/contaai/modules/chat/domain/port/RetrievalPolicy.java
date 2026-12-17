package xyz.orioportfolio.contaai.modules.chat.domain.port;

/** Cuántos fragmentos se recuperan y con qué similitud mínima. */
public interface RetrievalPolicy {

	int topK();

	double minScore();
}
