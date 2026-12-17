package xyz.orioportfolio.contaai.modules.chat.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import xyz.orioportfolio.contaai.modules.chat.domain.port.RetrievalPolicy;

/** RAG_TOP_K y RAG_MIN_SCORE. */
@ConfigurationProperties("app.rag")
public record RagProperties(int topK, double minScore) implements RetrievalPolicy {

	public RagProperties {
		if (topK < 1) {
			throw new IllegalArgumentException("RAG_TOP_K debe ser mayor que 0.");
		}
		if (minScore < -1 || minScore > 1) {
			throw new IllegalArgumentException("RAG_MIN_SCORE debe estar entre -1 y 1.");
		}
	}

	@Configuration(proxyBeanMethods = false)
	@EnableConfigurationProperties(RagProperties.class)
	static class Registration {
	}
}
