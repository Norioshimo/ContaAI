package xyz.orioportfolio.contaai.shared.security;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Clave para firmar y validar los JWT (HS256). Sale de JWT_SECRET: Base64 de al menos 32 bytes.
 * Si falta o es corta, el binding falla y el backend no arranca.
 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret) {

	static final int MIN_SECRET_BYTES = 32;

	public JwtProperties {
		decode(secret);
	}

	public SecretKey secretKey() {
		return new SecretKeySpec(decode(secret), "HmacSHA256");
	}

	private static byte[] decode(String secret) {
		if (secret == null || secret.isBlank()) {
			throw new IllegalArgumentException("Falta JWT_SECRET: definir en .env un valor en Base64 de al menos "
					+ MIN_SECRET_BYTES + " bytes (p. ej. openssl rand -base64 32).");
		}
		byte[] bytes;
		try {
			bytes = Base64.getDecoder().decode(secret.trim());
		}
		catch (IllegalArgumentException ex) {
			throw new IllegalArgumentException("JWT_SECRET no es Base64 válido.", ex);
		}
		if (bytes.length < MIN_SECRET_BYTES) {
			throw new IllegalArgumentException("JWT_SECRET tiene " + bytes.length + " bytes; el mínimo es "
					+ MIN_SECRET_BYTES + ".");
		}
		return bytes;
	}
}
