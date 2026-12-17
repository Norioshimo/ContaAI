package xyz.orioportfolio.contaai.modules.chat.infrastructure.persistence;

import java.util.List;

import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;
import xyz.orioportfolio.contaai.modules.chat.domain.model.Message;
import xyz.orioportfolio.contaai.modules.chat.domain.model.MessageSource;

final class ConversationMapper {

	private ConversationMapper() {
	}

	/** Recorre mensajes y fuentes (carga diferida): hay que llamarlo dentro de una transacción. */
	static Conversation toDomain(ConversationJpaEntity entity) {
		return restore(entity, entity.getMessages().stream().map(ConversationMapper::toDomain).toList());
	}

	/** Sin mensajes, para los listados. */
	static Conversation toSummary(ConversationJpaEntity entity) {
		return restore(entity, List.of());
	}

	static MessageJpaEntity toJpa(Message message, ConversationJpaEntity conversation) {
		MessageJpaEntity entity = new MessageJpaEntity();
		entity.setId(message.id());
		entity.setConversation(conversation);
		entity.setRole(message.role());
		entity.setContent(message.content());
		entity.setGrounded(message.grounded());
		entity.setCreatedAt(message.createdAt());
		message.sources().forEach(source -> entity.getSources().add(toJpa(source, entity)));
		return entity;
	}

	private static MessageSourceJpaEntity toJpa(MessageSource source, MessageJpaEntity message) {
		MessageSourceJpaEntity entity = new MessageSourceJpaEntity();
		entity.setId(source.id());
		entity.setMessage(message);
		entity.setRef(source.ref());
		entity.setDocumentId(source.documentId());
		entity.setChunkId(source.chunkId());
		entity.setFilename(source.filename());
		entity.setPageNumber(source.pageNumber());
		entity.setRelevanceScore((float) source.relevanceScore());
		entity.setExcerpt(source.excerpt());
		return entity;
	}

	private static Conversation restore(ConversationJpaEntity entity, List<Message> messages) {
		return Conversation.restore(entity.getId(), entity.getCompanyId(), entity.getUserId(), entity.getTitle(),
				entity.getCreatedAt(), entity.getUpdatedAt(), messages);
	}

	private static Message toDomain(MessageJpaEntity entity) {
		return new Message(entity.getId(), entity.getRole(), entity.getContent(), entity.getGrounded(),
				entity.getCreatedAt(), entity.getSources().stream().map(ConversationMapper::toDomain).toList());
	}

	private static MessageSource toDomain(MessageSourceJpaEntity entity) {
		// La columna es real: convertir por texto evita que 0.9 salga como 0.8999999761581421.
		double score = Double.parseDouble(Float.toString(entity.getRelevanceScore()));
		return new MessageSource(entity.getId(), entity.getRef(), entity.getDocumentId(), entity.getChunkId(),
				entity.getFilename(), entity.getPageNumber(), score, entity.getExcerpt());
	}
}
