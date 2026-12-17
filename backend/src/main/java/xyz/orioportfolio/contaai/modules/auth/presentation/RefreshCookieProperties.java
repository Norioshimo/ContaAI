package xyz.orioportfolio.contaai.modules.auth.presentation;

import java.time.Duration;
import java.util.Objects;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cookie del refresh token.
 *
 * @param secure si lleva el atributo Secure (REFRESH_COOKIE_SECURE; true en producción con HTTPS)
 * @param maxAge duración de la cookie (JWT_REFRESH_TTL)
 */
@ConfigurationProperties("app.auth.refresh-cookie")
public record RefreshCookieProperties(boolean secure, Duration maxAge) {

	public RefreshCookieProperties {
		Objects.requireNonNull(maxAge, "app.auth.refresh-cookie.max-age");
	}
}
