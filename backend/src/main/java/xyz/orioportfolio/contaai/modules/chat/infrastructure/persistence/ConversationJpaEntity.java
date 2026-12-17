package xyz.orioportfolio.contaai.modules.chat.infrastructure.persistence;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "conversation")
@Getter
@Setter
@NoArgsConstructor
public class ConversationJpaEntity {

	@Id
	private UUID id;

	/** FK a company (módulo companies): se guarda solo el id. */
	@Column(name = "company_id", nullable = false)
	private UUID companyId;

	/** FK a app_user (módulo users): se guarda solo el id. */
	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(length = 120)
	private String title;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL)
	@OrderBy("createdAt")
	private List<MessageJpaEntity> messages = new ArrayList<>();
}
