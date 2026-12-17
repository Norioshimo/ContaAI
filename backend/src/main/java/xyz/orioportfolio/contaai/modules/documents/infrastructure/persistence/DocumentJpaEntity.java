package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;

@Entity
@Table(name = "document")
@Getter
@Setter
@NoArgsConstructor
public class DocumentJpaEntity {

	@Id
	private UUID id;

	/** FK a company (módulo companies): se guarda solo el id. */
	@Column(name = "company_id", nullable = false)
	private UUID companyId;

	/** FK a app_user (módulo users): se guarda solo el id. */
	@Column(name = "uploaded_by", nullable = false)
	private UUID uploadedBy;

	@Column(nullable = false, length = 255)
	private String filename;

	@Enumerated(EnumType.STRING)
	@Column(name = "file_type", nullable = false, length = 10)
	private FileType fileType;

	@Column(name = "mime_type", nullable = false, length = 100)
	private String mimeType;

	@Column(name = "file_size", nullable = false)
	private long fileSize;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(name = "checksum_sha256", nullable = false, length = 64)
	private String checksumSha256;

	@Column(name = "storage_key", nullable = false, length = 500)
	private String storageKey;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private DocumentStatus status;

	@Column(name = "total_chunks")
	private Integer totalChunks;

	@Column(name = "error_message", columnDefinition = "text")
	private String errorMessage;

	@Column(nullable = false)
	private int attempts;

	@Column(name = "processing_started_at")
	private Instant processingStartedAt;

	@Column(name = "processed_at")
	private Instant processedAt;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
}
