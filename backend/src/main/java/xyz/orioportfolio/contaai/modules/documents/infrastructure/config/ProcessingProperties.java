package xyz.orioportfolio.contaai.modules.documents.infrastructure.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import xyz.orioportfolio.contaai.modules.documents.domain.port.ProcessingPolicy;

/**
 * Parámetros del procesamiento, desde CHUNK_SIZE_TOKENS, CHUNK_OVERLAP_TOKENS, PROCESSING_MAX_ATTEMPTS y
 * PROCESSING_STALE_MINUTES. Es el adaptador del puerto {@link ProcessingPolicy}.
 */
@ConfigurationProperties("app.processing")
public record ProcessingProperties(int chunkSizeTokens, int chunkOverlapTokens, int maxAttempts, Duration staleAfter)
		implements ProcessingPolicy {

	public ProcessingProperties {
		if (chunkSizeTokens < 1) {
			throw new IllegalArgumentException("CHUNK_SIZE_TOKENS debe ser mayor que 0.");
		}
		if (chunkOverlapTokens < 0 || chunkOverlapTokens >= chunkSizeTokens) {
			throw new IllegalArgumentException("CHUNK_OVERLAP_TOKENS debe estar entre 0 y CHUNK_SIZE_TOKENS.");
		}
		if (maxAttempts < 1) {
			throw new IllegalArgumentException("PROCESSING_MAX_ATTEMPTS debe ser mayor que 0.");
		}
		if (staleAfter == null || staleAfter.isNegative() || staleAfter.isZero()) {
			throw new IllegalArgumentException("PROCESSING_STALE_MINUTES debe ser mayor que 0.");
		}
	}

	@Configuration(proxyBeanMethods = false)
	@EnableConfigurationProperties(ProcessingProperties.class)
	static class Registration {
	}
}
