package xyz.orioportfolio.contaai.modules.auth.domain.model;

/**
 * Token recién emitido: {@code value} es el valor en claro que va a la cookie y nunca se persiste;
 * {@code token} es la entidad con su hash, que sí se guarda.
 */
public record IssuedRefreshToken(String value, RefreshToken token) {
}
