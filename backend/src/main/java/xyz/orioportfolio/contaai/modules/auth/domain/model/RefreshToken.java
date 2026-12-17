package xyz.orioportfolio.contaai.modules.auth.domain.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

/**
 * Refresh token opaco de una sesión. Solo se guarda el SHA-256 de su valor: el valor en claro
 * existe únicamente en el {@link IssuedRefreshToken} que se entrega al cliente.
 */
public class RefreshToken {

	private static final SecureRandom RANDOM = new SecureRandom();
	private static final int TOKEN_BYTES = 32;

	private final UUID id;
	private final UUID userId;
	private final String tokenHash;
	private final Instant expiresAt;
	private Instant revokedAt;
	private final Instant createdAt;

	private RefreshToken(UUID id, UUID userId, String tokenHash, Instant expiresAt, Instant revokedAt,
			Instant createdAt) {
		this.id = Objects.requireNonNull(id, "id");
		this.userId = Objects.requireNonNull(userId, "userId");
		this.tokenHash = Objects.requireNonNull(tokenHash, "tokenHash");
		this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
		this.revokedAt = revokedAt;
		this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
	}

	/** Emite un token nuevo: 32 bytes aleatorios en Base64URL, de los que se guarda solo el hash. */
	public static IssuedRefreshToken issue(UUID userId, Duration ttl, Instant now) {
		byte[] bytes = new byte[TOKEN_BYTES];
		RANDOM.nextBytes(bytes);
		String value = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		RefreshToken token = new RefreshToken(UUID.randomUUID(), userId, hash(value), now.plus(ttl), null, now);
		return new IssuedRefreshToken(value, token);
	}

	/** Reconstruye un token ya persistido. */
	public static RefreshToken restore(UUID id, UUID userId, String tokenHash, Instant expiresAt, Instant revokedAt,
			Instant createdAt) {
		return new RefreshToken(id, userId, tokenHash, expiresAt, revokedAt, createdAt);
	}

	/** SHA-256 en hexadecimal (64 caracteres) del valor en claro. */
	public static String hash(String value) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 no disponible", ex);
		}
	}

	/** Revoca el token. Si ya estaba revocado conserva la fecha original. */
	public void revoke(Instant now) {
		if (revokedAt == null) {
			revokedAt = now;
		}
	}

	/** Se puede usar si no fue revocado y todavía no venció. */
	public boolean isUsable(Instant now) {
		return revokedAt == null && now.isBefore(expiresAt);
	}

	public UUID id() {
		return id;
	}

	public UUID userId() {
		return userId;
	}

	public String tokenHash() {
		return tokenHash;
	}

	public Instant expiresAt() {
		return expiresAt;
	}

	public Instant revokedAt() {
		return revokedAt;
	}

	public Instant createdAt() {
		return createdAt;
	}
}
