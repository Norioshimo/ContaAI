package xyz.orioportfolio.contaai.modules.auth.domain.port;

import java.time.Duration;

/** Duración de los tokens de sesión. */
public interface TokenPolicy {

	Duration accessTokenTtl();

	Duration refreshTokenTtl();
}
