package xyz.orioportfolio.contaai.modules.users.domain.model;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.users.domain.exception.InvalidCurrentPasswordException;
import xyz.orioportfolio.contaai.modules.users.domain.exception.PasswordReuseException;
import xyz.orioportfolio.contaai.modules.users.domain.exception.SelfModificationNotAllowedException;

/**
 * Usuario de la plataforma. Pertenece a una sola empresa, salvo el SUPER_ADMIN, que no tiene empresa.
 * El ADMIN de la empresa lo crea con una contraseña inicial que debe cambiar en el primer login.
 */
public class User {

	private final UUID id;
	private final UUID companyId;
	private String name;
	private final String email;
	private String passwordHash;
	private UserRole role;
	private UserStatus status;
	private boolean mustChangePassword;
	private final Instant createdAt;
	private Instant updatedAt;

	private User(UUID id, UUID companyId, String name, String email, String passwordHash, UserRole role,
			UserStatus status, boolean mustChangePassword, Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "id");
		this.name = requireName(name);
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

	/**
	 * Alta de un usuario de empresa: activo y obligado a cambiar la contraseña inicial.
	 * El email se guarda sin espacios y en minúsculas.
	 */
	public static User create(UUID companyId, String name, String email, String passwordHash, UserRole role,
			Instant now) {
		Objects.requireNonNull(companyId, "companyId");
		return new User(UUID.randomUUID(), companyId, name, normalizeEmail(email), passwordHash, requireCompanyRole(role),
				UserStatus.ACTIVE, true, now, now);
	}

	/** Reconstruye un usuario ya persistido. */
	public static User restore(UUID id, UUID companyId, String name, String email, String passwordHash,
			UserRole role, UserStatus status, boolean mustChangePassword, Instant createdAt, Instant updatedAt) {
		return new User(id, companyId, name, email, passwordHash, role, status, mustChangePassword, createdAt,
				updatedAt);
	}

	/** Email como se guarda y se compara: sin espacios y en minúsculas. */
	public static String normalizeEmail(String email) {
		Objects.requireNonNull(email, "email");
		return email.strip().toLowerCase(Locale.ROOT);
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
		touch(now);
	}

	public void rename(String name, Instant now) {
		this.name = requireName(name);
		touch(now);
	}

	/**
	 * Cambia el rol dentro de la empresa. Quien actúa no puede cambiar el suyo: así la empresa nunca
	 * se queda sin ADMIN por error.
	 */
	public void changeRole(UserRole newRole, UUID actorId, Instant now) {
		requireCompanyRole(newRole);
		if (newRole == role) {
			return;
		}
		if (id.equals(actorId)) {
			throw new SelfModificationNotAllowedException();
		}
		this.role = newRole;
		touch(now);
	}

	/** Deshabilita el usuario. Quien actúa no puede deshabilitarse a sí mismo. Idempotente. */
	public void disable(UUID actorId, Instant now) {
		if (id.equals(actorId)) {
			throw new SelfModificationNotAllowedException();
		}
		this.status = UserStatus.DISABLED;
		touch(now);
	}

	/** Habilita el usuario. Idempotente. */
	public void enable(Instant now) {
		this.status = UserStatus.ACTIVE;
		touch(now);
	}

	/** Reemplaza la contraseña (la elige el ADMIN) y obliga al usuario a cambiarla en el próximo login. */
	public void resetPassword(String newHash, Instant now) {
		this.passwordHash = Objects.requireNonNull(newHash, "newHash");
		this.mustChangePassword = true;
		touch(now);
	}

	public boolean isActive() {
		return status == UserStatus.ACTIVE;
	}

	private void touch(Instant now) {
		this.updatedAt = Objects.requireNonNull(now, "now");
	}

	private static String requireName(String name) {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("El usuario debe tener nombre.");
		}
		return name.strip();
	}

	private static UserRole requireCompanyRole(UserRole role) {
		Objects.requireNonNull(role, "role");
		if (role == UserRole.SUPER_ADMIN) {
			throw new IllegalArgumentException("Un usuario de empresa no puede ser SUPER_ADMIN.");
		}
		return role;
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
