package xyz.orioportfolio.contaai.modules.companies.infrastructure.persistence;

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
import xyz.orioportfolio.contaai.modules.companies.domain.model.CompanyStatus;

@Entity
@Table(name = "company")
@Getter
@Setter
@NoArgsConstructor
public class CompanyJpaEntity {

	@Id
	private UUID id;

	@Column(nullable = false, length = 150)
	private String name;

	@Column(name = "legal_name", length = 200)
	private String legalName;

	@Column(name = "tax_identifier", length = 30, unique = true)
	private String taxIdentifier;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private CompanyStatus status;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
}
