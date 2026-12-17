package xyz.orioportfolio.contaai.modules.auth.domain.port;

import java.time.Instant;
import java.util.UUID;

/** Emite el access token (JWT) de una sesión. */
public interface AccessTokenIssuer {

	/**
	 * @param companyId          null para el SUPER_ADMIN
	 * @param mustChangePassword si es true, el token lo indica y la API queda restringida
	 */
	String issue(UUID userId, String role, UUID companyId, boolean mustChangePassword, Instant now);
}
