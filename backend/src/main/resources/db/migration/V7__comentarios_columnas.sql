-- Descripción de cada tabla y columna, visible en el catálogo de PostgreSQL (psql \d+, DBeaver, pgAdmin).
-- Toda columna nueva lleva su COMMENT ON en la migración que la crea.

COMMENT ON TABLE company IS 'Empresas (tenants). Cada una solo ve sus propios usuarios, documentos y conversaciones.';
COMMENT ON COLUMN company.id IS 'Identificador único de la empresa.';
COMMENT ON COLUMN company.name IS 'Nombre con el que se muestra la empresa.';
COMMENT ON COLUMN company.legal_name IS 'Razón social. Opcional.';
COMMENT ON COLUMN company.tax_identifier IS 'Identificador tributario (p. ej. RUC). Opcional y único.';
COMMENT ON COLUMN company.status IS 'Estado de la empresa: ACTIVE o SUSPENDED.';
COMMENT ON COLUMN company.created_at IS 'Fecha y hora de creación.';
COMMENT ON COLUMN company.updated_at IS 'Fecha y hora de la última modificación.';

COMMENT ON TABLE app_user IS 'Usuarios que inician sesión en la aplicación.';
COMMENT ON COLUMN app_user.id IS 'Identificador único del usuario.';
COMMENT ON COLUMN app_user.company_id IS 'Empresa a la que pertenece. Nulo solo para SUPER_ADMIN.';
COMMENT ON COLUMN app_user.name IS 'Nombre del usuario.';
COMMENT ON COLUMN app_user.email IS 'Correo con el que inicia sesión. Único sin distinguir mayúsculas.';
COMMENT ON COLUMN app_user.password_hash IS 'Hash BCrypt de la contraseña. Nunca se guarda en texto plano.';
COMMENT ON COLUMN app_user.role IS 'Rol: SUPER_ADMIN, ADMIN, MANAGER o USER.';
COMMENT ON COLUMN app_user.status IS 'Estado de la cuenta: ACTIVE o DISABLED.';
COMMENT ON COLUMN app_user.must_change_password IS 'Indica si debe cambiar la contraseña antes de seguir usando la aplicación.';
COMMENT ON COLUMN app_user.created_at IS 'Fecha y hora de creación.';
COMMENT ON COLUMN app_user.updated_at IS 'Fecha y hora de la última modificación.';

COMMENT ON TABLE refresh_token IS 'Refresh tokens que permiten renovar la sesión sin volver a ingresar la contraseña.';
COMMENT ON COLUMN refresh_token.id IS 'Identificador único del token.';
COMMENT ON COLUMN refresh_token.user_id IS 'Usuario dueño de la sesión.';
COMMENT ON COLUMN refresh_token.token_hash IS 'SHA-256 en hexadecimal del token. El token original no se guarda.';
COMMENT ON COLUMN refresh_token.expires_at IS 'Fecha y hora en que vence.';
COMMENT ON COLUMN refresh_token.revoked_at IS 'Fecha y hora en que se revocó. Nulo si no fue revocado.';
COMMENT ON COLUMN refresh_token.created_at IS 'Fecha y hora de emisión.';

COMMENT ON TABLE document IS 'Documentos cargados por cada empresa. El archivo se guarda fuera de la base de datos.';
COMMENT ON COLUMN document.id IS 'Identificador único del documento.';
COMMENT ON COLUMN document.company_id IS 'Empresa dueña del documento.';
COMMENT ON COLUMN document.uploaded_by IS 'Usuario que lo cargó.';
COMMENT ON COLUMN document.filename IS 'Nombre original del archivo, sanitizado.';
COMMENT ON COLUMN document.file_type IS 'Formato del archivo: PDF, DOCX o TXT.';
COMMENT ON COLUMN document.mime_type IS 'Tipo MIME del archivo.';
COMMENT ON COLUMN document.file_size IS 'Tamaño del archivo en bytes.';
COMMENT ON COLUMN document.checksum_sha256 IS 'SHA-256 del contenido. Impide cargar dos veces el mismo archivo en una empresa.';
COMMENT ON COLUMN document.storage_key IS 'Clave con la que se localiza el archivo en el almacenamiento.';
COMMENT ON COLUMN document.status IS 'Estado del procesamiento: PENDING, PROCESSING, COMPLETED o FAILED.';
COMMENT ON COLUMN document.total_chunks IS 'Cantidad de fragmentos generados. Nulo mientras no se haya procesado.';
COMMENT ON COLUMN document.error_message IS 'Motivo del último error de procesamiento.';
COMMENT ON COLUMN document.attempts IS 'Cantidad de intentos de procesamiento realizados.';
COMMENT ON COLUMN document.processing_started_at IS 'Inicio del procesamiento en curso. Sirve para detectar procesos colgados.';
COMMENT ON COLUMN document.processed_at IS 'Fecha y hora en que terminó el procesamiento.';
COMMENT ON COLUMN document.created_at IS 'Fecha y hora de carga.';
COMMENT ON COLUMN document.updated_at IS 'Fecha y hora de la última modificación.';

COMMENT ON TABLE document_chunk IS 'Fragmentos de texto de cada documento, con su embedding para la búsqueda por similitud.';
COMMENT ON COLUMN document_chunk.id IS 'Identificador único del fragmento.';
COMMENT ON COLUMN document_chunk.company_id IS 'Empresa dueña. Se duplica para filtrar la búsqueda vectorial sin un JOIN.';
COMMENT ON COLUMN document_chunk.document_id IS 'Documento del que proviene el fragmento.';
COMMENT ON COLUMN document_chunk.chunk_index IS 'Posición del fragmento dentro del documento.';
COMMENT ON COLUMN document_chunk.content IS 'Texto del fragmento.';
COMMENT ON COLUMN document_chunk.page_number IS 'Página de origen. Nulo en DOCX y TXT.';
COMMENT ON COLUMN document_chunk.token_count IS 'Cantidad de tokens del texto.';
COMMENT ON COLUMN document_chunk.embedding IS 'Vector de 768 dimensiones que representa el significado del texto.';
COMMENT ON COLUMN document_chunk.created_at IS 'Fecha y hora de creación.';

COMMENT ON TABLE conversation IS 'Conversaciones de cada usuario con el asistente.';
COMMENT ON COLUMN conversation.id IS 'Identificador único de la conversación.';
COMMENT ON COLUMN conversation.company_id IS 'Empresa en cuyo contexto se conversa.';
COMMENT ON COLUMN conversation.user_id IS 'Usuario dueño de la conversación.';
COMMENT ON COLUMN conversation.title IS 'Título. Se genera con la primera pregunta y se puede renombrar.';
COMMENT ON COLUMN conversation.created_at IS 'Fecha y hora de creación.';
COMMENT ON COLUMN conversation.updated_at IS 'Fecha y hora de la última actividad. Ordena la lista de conversaciones.';

COMMENT ON TABLE message IS 'Mensajes de una conversación: preguntas del usuario y respuestas del asistente.';
COMMENT ON COLUMN message.id IS 'Identificador único del mensaje.';
COMMENT ON COLUMN message.conversation_id IS 'Conversación a la que pertenece.';
COMMENT ON COLUMN message.role IS 'Autor del mensaje: USER o ASSISTANT.';
COMMENT ON COLUMN message.content IS 'Texto del mensaje.';
COMMENT ON COLUMN message.grounded IS 'Indica si la respuesta está respaldada por documentos. Nulo en mensajes del usuario.';
COMMENT ON COLUMN message.created_at IS 'Fecha y hora de envío de la pregunta o de la respuesta.';

COMMENT ON TABLE message_source IS 'Fragmentos de documentos citados en cada respuesta del asistente.';
COMMENT ON COLUMN message_source.id IS 'Identificador único de la fuente.';
COMMENT ON COLUMN message_source.message_id IS 'Respuesta que la cita.';
COMMENT ON COLUMN message_source.ref IS 'Número [n] con el que se cita en el texto de la respuesta.';
COMMENT ON COLUMN message_source.document_id IS 'Documento citado. Queda nulo si se elimina.';
COMMENT ON COLUMN message_source.chunk_id IS 'Fragmento citado. Queda nulo si se elimina.';
COMMENT ON COLUMN message_source.filename IS 'Copia del nombre del archivo, que se conserva aunque se elimine el documento.';
COMMENT ON COLUMN message_source.page_number IS 'Página citada. Nulo en DOCX y TXT.';
COMMENT ON COLUMN message_source.relevance_score IS 'Similitud coseno entre la pregunta y el fragmento.';
COMMENT ON COLUMN message_source.excerpt IS 'Extracto del texto citado.';
