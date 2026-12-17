package xyz.orioportfolio.contaai.modules.auth.infrastructure.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;

@Repository
public class RefreshTokenRepositoryAdapter implements RefreshTokenRepository {

	private final SpringDataRefreshTokenRepository springDataRepository;

	RefreshTokenRepositoryAdapter(SpringDataRefreshTokenRepository springDataRepository) {
		this.springDataRepository = springDataRepository;
	}

	@Override
	public RefreshToken save(RefreshToken token) {
		return RefreshTokenMapper.toDomain(springDataRepository.save(RefreshTokenMapper.toJpa(token)));
	}

	@Override
	public Optional<RefreshToken> findByHash(String tokenHash) {
		return springDataRepository.findByTokenHash(tokenHash).map(RefreshTokenMapper::toDomain);
	}

	@Override
	public void revokeAllByUser(UUID userId, Instant now) {
		springDataRepository.revokeAllByUser(userId, now);
	}

	@Override
	public void revokeAllByUserExcept(UUID userId, String keptTokenHash, Instant now) {
		springDataRepository.revokeAllByUserExcept(userId, keptTokenHash, now);
	}

	@Override
	public void revokeAllByCompany(UUID companyId, Instant now) {
		springDataRepository.revokeAllByCompany(companyId, now);
	}
}
