package xyz.orioportfolio.contaai.modules.documents.application.result;

/** Cantidad de documentos de una empresa; {@code inProgress} reúne PENDING y PROCESSING. */
public record DocumentStats(long total, long completed, long inProgress, long failed) {
}
