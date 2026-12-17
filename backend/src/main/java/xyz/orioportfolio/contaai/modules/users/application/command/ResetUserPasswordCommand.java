package xyz.orioportfolio.contaai.modules.users.application.command;

import java.util.UUID;

public record ResetUserPasswordCommand(UUID companyId, UUID userId, String newPassword) {
}
