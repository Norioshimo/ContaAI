package xyz.orioportfolio.contaai.modules.auth.presentation.dto;

import xyz.orioportfolio.contaai.modules.auth.application.result.AuthResult;

/**
 * Sesión abierta o renovada. El refresh token no va aquí: viaja en la cookie HttpOnly.
 *
 * @param expiresIn segundos de vida del access token
 */
public record AuthResponse(String accessToken, long expiresIn, SessionUserResponse user) {

	public static AuthResponse from(AuthResult result) {
		return new AuthResponse(result.accessToken(), result.expiresIn(), SessionUserResponse.from(result.user()));
	}
}
