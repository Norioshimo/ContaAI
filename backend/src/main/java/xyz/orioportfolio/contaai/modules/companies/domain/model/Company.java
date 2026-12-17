package xyz.orioportfolio.contaai.modules.companies.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Empresa cliente. Base mínima para el login; SPEC 03 agrega su creación y gestión. */
public class Company {

	private final UUID id;
	private final String name;
	private final String legalName;
	private final String taxIdentifier;
	private final CompanyStatus status;
	private final Instant createdAt;
	private final Instant updatedAt;

	private Company(UUID id, String name, String legalName, String taxIdentifier, CompanyStatus status,
			Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "id");
		this.name = Objects.requireNonNull(name, "name");
		this.legalName = legalName;
		this.taxIdentifier = taxIdentifier;
		this.status = Objects.requireNonNull(status, "status");
		this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
		this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
	}

	/** Reconstruye una empresa ya persistida. */
	public static Company restore(UUID id, String name, String legalName, String taxIdentifier,
			CompanyStatus status, Instant createdAt, Instant updatedAt) {
		return new Company(id, name, legalName, taxIdentifier, status, createdAt, updatedAt);
	}

	public boolean isActive() {
		return status == CompanyStatus.ACTIVE;
	}

	public UUID id() {
		return id;
	}

	public String name() {
		return name;
	}

	public String legalName() {
		return legalName;
	}

	public String taxIdentifier() {
		return taxIdentifier;
	}

	public CompanyStatus status() {
		return status;
	}

	public Instant createdAt() {
		return createdAt;
	}

	public Instant updatedAt() {
		return updatedAt;
	}
}
