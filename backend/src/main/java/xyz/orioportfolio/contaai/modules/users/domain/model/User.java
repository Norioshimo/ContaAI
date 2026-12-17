package xyz.orioportfolio.contaai.modules.users.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.users.domain.exception.InvalidCurrentPasswordException;
import xyz.orioportfolio.contaai.modules.users.domain.exception.PasswordReuseException;

/**
 * Usuario de la plataforma. Pertenece a una sola empresa, salvo el SUPER_ADMIN, que no tiene empresa.
 * Base mínima para el login; SPEC 03 agrega su creación y gestión.
 */
public class User {

	private final UUID id;
	private final UUID companyId;
	private final String name;
	private final String email;
	private String passwordHash;
	private final UserRole role;
	private final UserStatus status;
	private boolean mustChangePassword;
	private final Instant createdAt;
	private Instant updatedAt;

	private User(UUID id, UUID companyId, String name, String email, String passwordHash, UserRole role,
			UserStatus status, boolean mustChangePassword, Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "id");
		this.name = Objects.requireNonNull(name, "name");
		this.email = Objects.requireNonNull(email, "email");
		this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
		this.role = Objects.requireNonNull(role, "role");
		this.status = Objects.requireNonNull(status, "status");
		this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
		this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
		if ((role == UserRole.SUPER_ADMIN) != (companyId == null)) {
			throw new IllegalArgumentException("Solo el SUPER_ADMIN no tiene empresa.");
		}
		this.companyId = companyId;
		this.mustChangePassword = mustChangePassword;
	}

	/** Reconstruye un usuario ya persistido. */
	public static User restore(UUID id, UUID companyId, String name, String email, String passwordHash,
			UserRole role, UserStatus status, boolean mustChangePassword, Instant createdAt, Instant updatedAt) {
		return new User(id, companyId, name, email, passwordHash, role, status, mustChangePassword, createdAt,
				updatedAt);
	}

	/**
	 * Cambia la contraseña del propio usuario y quita la obligación de cambiarla.
	 *
	 * @param currentOk si la contraseña actual informada coincide con la guardada
	 * @param reused    si la nueva contraseña es igual a la actual
	 * @param newHash   hash de la nueva contraseña
	 */
	public void changePassword(boolean currentOk, boolean reused, String newHash, Instant now) {
		if (!currentOk) {
			throw new InvalidCurrentPasswordException();
		}
		if (reused) {
			throw new PasswordReuseException();
		}
		this.passwordHash = Objects.requireNonNull(newHash, "newHash");
		this.mustChangePassword = false;
		this.updatedAt = Objects.requireNonNull(now, "now");
	}

	public boolean isActive() {
		return status == UserStatus.ACTIVE;
	}

	public UUID id() {
		return id;
	}

	public UUID companyId() {
		return companyId;
	}

	public String name() {
		return name;
	}

	public String email() {
		return email;
	}

	public String passwordHash() {
		return passwordHash;
	}

	public UserRole role() {
		return role;
	}

	public UserStatus status() {
		return status;
	}

	public boolean mustChangePassword() {
		return mustChangePassword;
	}

	public Instant createdAt() {
		return createdAt;
	}

	public Instant updatedAt() {
		return updatedAt;
	}
}
