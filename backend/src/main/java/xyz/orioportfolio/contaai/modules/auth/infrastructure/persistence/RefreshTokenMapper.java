package xyz.orioportfolio.contaai.modules.auth.infrastructure.persistence;

import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;

final class RefreshTokenMapper {

	private RefreshTokenMapper() {
	}

	static RefreshToken toDomain(RefreshTokenJpaEntity entity) {
		return RefreshToken.restore(entity.getId(), entity.getUserId(), entity.getTokenHash(), entity.getExpiresAt(),
				entity.getRevokedAt(), entity.getCreatedAt());
	}

	static RefreshTokenJpaEntity toJpa(RefreshToken token) {
		RefreshTokenJpaEntity entity = new RefreshTokenJpaEntity();
		entity.setId(token.id());
		entity.setUserId(token.userId());
		entity.setTokenHash(token.tokenHash());
		entity.setExpiresAt(token.expiresAt());
		entity.setRevokedAt(token.revokedAt());
		entity.setCreatedAt(token.createdAt());
		return entity;
	}
}
