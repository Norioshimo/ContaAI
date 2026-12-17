package xyz.orioportfolio.contaai.modules.auth.presentation;

import java.time.Duration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Arma y borra la cookie {@code refresh_token}: HttpOnly (el JavaScript no la lee), SameSite=Lax y
 * limitada a {@code /api/v1/auth}, el único lugar donde se usa.
 */
@Component
@EnableConfigurationProperties(RefreshCookieProperties.class)
public class RefreshCookieFactory {

	public static final String COOKIE_NAME = "refresh_token";
	static final String COOKIE_PATH = "/api/v1/auth";

	private final RefreshCookieProperties properties;

	public RefreshCookieFactory(RefreshCookieProperties properties) {
		this.properties = properties;
	}

	public ResponseCookie create(String refreshToken) {
		return build(refreshToken, properties.maxAge());
	}

	public ResponseCookie clear() {
		return build("", Duration.ZERO);
	}

	private ResponseCookie build(String value, Duration maxAge) {
		return ResponseCookie.from(COOKIE_NAME, value)
				.httpOnly(true)
				.secure(properties.secure())
				.sameSite("Lax")
				.path(COOKIE_PATH)
				.maxAge(maxAge)
				.build();
	}
}
