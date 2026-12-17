package xyz.orioportfolio.contaai.modules.chat.application.result;

/** Conversaciones de toda la empresa y, de ellas, las del usuario que consulta. */
public record ConversationStats(long companyTotal, long mine) {
}
