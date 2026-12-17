package xyz.orioportfolio.contaai.modules.users.infrastructure.persistence;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserRole;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserStatus;

@Entity
@Table(name = "app_user")
@Getter
@Setter
@NoArgsConstructor
public class UserJpaEntity {

	@Id
	private UUID id;

	/** FK a company (módulo companies): se guarda solo el id. */
	@Column(name = "company_id")
	private UUID companyId;

	@Column(nullable = false, length = 150)
	private String name;

	@Column(nullable = false, length = 254)
	private String email;

	@Column(name = "password_hash", nullable = false, length = 100)
	private String passwordHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private UserRole role;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private UserStatus status;

	@Column(name = "must_change_password", nullable = false)
	private boolean mustChangePassword;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
}
