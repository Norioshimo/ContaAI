package xyz.orioportfolio.contaai.modules.auth.application.command;

import java.util.UUID;

/**
 * @param userId              usuario autenticado (del JWT)
 * @param currentRefreshToken refresh token de la sesión actual, que se conserva; puede ser null
 */
public record ChangePasswordCommand(UUID userId, String currentPassword, String newPassword,
		String currentRefreshToken) {
}
