package xyz.orioportfolio.contaai.modules.companies.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Empresa cliente. La administra el SUPER_ADMIN; sus miembros solo ven y editan sus datos básicos. */
public class Company {

	private final UUID id;
	private String name;
	private String legalName;
	private String taxIdentifier;
	private CompanyStatus status;
	private final Instant createdAt;
	private Instant updatedAt;

	private Company(UUID id, String name, String legalName, String taxIdentifier, CompanyStatus status,
			Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "id");
		this.name = requireName(name);
		this.legalName = legalName;
		this.taxIdentifier = taxIdentifier;
		this.status = Objects.requireNonNull(status, "status");
		this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
		this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
	}

	/** Alta de una empresa nueva: activa, con id propio. Los textos opcionales en blanco quedan en null. */
	public static Company create(String name, String legalName, String taxIdentifier, Instant now) {
		return new Company(UUID.randomUUID(), requireName(name), blankToNull(legalName), blankToNull(taxIdentifier),
				CompanyStatus.ACTIVE, now, now);
	}

	/** Reconstruye una empresa ya persistida. */
	public static Company restore(UUID id, String name, String legalName, String taxIdentifier,
			CompanyStatus status, Instant createdAt, Instant updatedAt) {
		return new Company(id, name, legalName, taxIdentifier, status, createdAt, updatedAt);
	}

	public void rename(String name, Instant now) {
		this.name = requireName(name);
		touch(now);
	}

	/** Reemplaza la razón social y el identificador fiscal; un valor en blanco los borra. */
	public void updateLegalData(String legalName, String taxIdentifier, Instant now) {
		this.legalName = blankToNull(legalName);
		this.taxIdentifier = blankToNull(taxIdentifier);
		touch(now);
	}

	/** Suspende la empresa: sus usuarios dejan de poder iniciar sesión. Idempotente. */
	public void suspend(Instant now) {
		this.status = CompanyStatus.SUSPENDED;
		touch(now);
	}

	/** Reactiva la empresa. Idempotente. */
	public void activate(Instant now) {
		this.status = CompanyStatus.ACTIVE;
		touch(now);
	}

	/** Normaliza un identificador fiscal como lo guarda la empresa (sin espacios; null si está en blanco). */
	public static String normalizeTaxIdentifier(String taxIdentifier) {
		return blankToNull(taxIdentifier);
	}

	public boolean isActive() {
		return status == CompanyStatus.ACTIVE;
	}

	private void touch(Instant now) {
		this.updatedAt = Objects.requireNonNull(now, "now");
	}

	private static String requireName(String name) {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("La empresa debe tener nombre.");
		}
		return name.strip();
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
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
