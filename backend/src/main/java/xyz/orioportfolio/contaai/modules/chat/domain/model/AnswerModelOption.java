package xyz.orioportfolio.contaai.modules.chat.domain.model;

/** Una opción disponible: {@code name} es el nombre del modelo configurado. */
public record AnswerModelOption(AnswerModel id, String name, boolean isDefault) {
}
