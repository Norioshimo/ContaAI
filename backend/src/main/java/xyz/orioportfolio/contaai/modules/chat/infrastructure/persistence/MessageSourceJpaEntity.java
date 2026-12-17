package xyz.orioportfolio.contaai.modules.chat.infrastructure.persistence;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "message_source")
@Getter
@Setter
@NoArgsConstructor
public class MessageSourceJpaEntity {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "message_id", nullable = false)
	private MessageJpaEntity message;

	@Column(nullable = false)
	private int ref;

	/** FK a document (módulo documents): se guarda solo el id; la base lo pone en null si se borra. */
	@Column(name = "document_id")
	private UUID documentId;

	/** FK a document_chunk (módulo documents): igual que documentId. */
	@Column(name = "chunk_id")
	private UUID chunkId;

	@Column(nullable = false, length = 255)
	private String filename;

	@Column(name = "page_number")
	private Integer pageNumber;

	@Column(name = "relevance_score", nullable = false)
	private float relevanceScore;

	@Column(nullable = false, columnDefinition = "text")
	private String excerpt;
}
