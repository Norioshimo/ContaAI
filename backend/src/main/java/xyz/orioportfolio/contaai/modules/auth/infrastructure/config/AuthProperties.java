package xyz.orioportfolio.contaai.modules.auth.infrastructure.config;

import java.time.Duration;
import java.util.Objects;

import org.springframework.boot.context.properties.ConfigurationProperties;

import xyz.orioportfolio.contaai.modules.auth.domain.port.TokenPolicy;

/** Duración de los tokens, tomada de JWT_ACCESS_TTL y JWT_REFRESH_TTL. */
@ConfigurationProperties("app.auth")
public record AuthProperties(Duration accessTtl, Duration refreshTtl) implements TokenPolicy {

	public AuthProperties {
		Objects.requireNonNull(accessTtl, "app.auth.access-ttl");
		Objects.requireNonNull(refreshTtl, "app.auth.refresh-ttl");
	}

	@Override
	public Duration accessTokenTtl() {
		return accessTtl;
	}

	@Override
	public Duration refreshTokenTtl() {
		return refreshTtl;
	}
}
