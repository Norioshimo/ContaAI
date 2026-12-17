package xyz.orioportfolio.contaai.modules.auth.application.command;

/** @param refreshToken valor de la cookie refresh_token; puede ser null si no vino */
public record RefreshSessionCommand(String refreshToken) {
}
