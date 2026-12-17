package xyz.orioportfolio.contaai.modules.documents.application.result;

import java.io.InputStream;

/** Archivo de un documento para descargar. Quien lo recibe debe cerrar {@code content}. */
public record DocumentContent(String filename, String mimeType, InputStream content) {
}
