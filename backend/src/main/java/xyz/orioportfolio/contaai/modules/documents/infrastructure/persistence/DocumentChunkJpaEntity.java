package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.Array;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "document_chunk")
@Getter
@Setter
@NoArgsConstructor
public class DocumentChunkJpaEntity {

	@Id
	private UUID id;

	/** FK a company (módulo companies): se guarda solo el id. */
	@Column(name = "company_id", nullable = false)
	private UUID companyId;

	@Column(name = "document_id", nullable = false)
	private UUID documentId;

	@Column(name = "chunk_index", nullable = false)
	private int chunkIndex;

	@Column(nullable = false, columnDefinition = "text")
	private String content;

	@Column(name = "page_number")
	private Integer pageNumber;

	@Column(name = "token_count", nullable = false)
	private int tokenCount;

	@JdbcTypeCode(SqlTypes.VECTOR)
	@Array(length = 768)
	@Column(nullable = false)
	private float[] embedding;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
}
