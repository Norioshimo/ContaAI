package xyz.orioportfolio.contaai.modules.auth.application.result;

/**
 * Sesión abierta o renovada.
 *
 * @param expiresIn    segundos de vida del access token
 * @param refreshToken valor en claro del refresh token, para la cookie; nunca va en el cuerpo
 */
public record AuthResult(String accessToken, long expiresIn, String refreshToken, SessionUserResult user) {
}
