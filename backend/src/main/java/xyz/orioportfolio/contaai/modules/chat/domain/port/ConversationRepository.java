package xyz.orioportfolio.contaai.modules.chat.domain.port;

import java.util.Optional;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

/** Conversaciones. Toda consulta se limita al dueño y a su empresa. */
public interface ConversationRepository {

	/** Guarda el agregado completo en una transacción. Los mensajes ya guardados no cambian. */
	void save(Conversation conversation);

	Optional<Conversation> findByIdAndOwner(UUID id, UUID userId, UUID companyId);

	/** Por {@code updatedAt} descendente. Las conversaciones vienen sin sus mensajes. */
	PageResult<Conversation> findAllByOwner(UUID userId, UUID companyId, PageQuery query);

	/** Cantidad de conversaciones de todos los usuarios de la empresa. Solo el número, sin contenido. */
	long countByCompany(UUID companyId);

	long countByOwner(UUID userId, UUID companyId);

	/** Borra la conversación con sus mensajes y fuentes. */
	void delete(Conversation conversation);
}
