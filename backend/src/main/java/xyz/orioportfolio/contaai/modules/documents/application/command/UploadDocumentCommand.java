package xyz.orioportfolio.contaai.modules.documents.application.command;

import java.io.InputStream;
import java.util.UUID;

/**
 * Carga de un archivo. El stream lo abre y lo cierra quien arma el comando (el controller).
 *
 * @param filename nombre original enviado por el cliente, sin sanitizar
 * @param size     tamaño en bytes
 */
public record UploadDocumentCommand(UUID companyId, UUID uploadedBy, String filename, long size, InputStream content) {
}
