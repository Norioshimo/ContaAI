package xyz.orioportfolio.contaai.modules.auth.domain.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;

public interface RefreshTokenRepository {

	RefreshToken save(RefreshToken token);

	Optional<RefreshToken> findByHash(String tokenHash);

	/** Revoca todos los tokens vigentes del usuario. */
	void revokeAllByUser(UUID userId, Instant now);

	/** Revoca los tokens vigentes del usuario salvo el de {@code keptTokenHash} (la sesión actual). */
	void revokeAllByUserExcept(UUID userId, String keptTokenHash, Instant now);

	/** Revoca los tokens vigentes de todos los usuarios de la empresa. */
	void revokeAllByCompany(UUID companyId, Instant now);
}
