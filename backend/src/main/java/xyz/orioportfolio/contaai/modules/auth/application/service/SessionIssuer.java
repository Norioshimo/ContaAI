package xyz.orioportfolio.contaai.modules.auth.application.service;

import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;

import xyz.orioportfolio.contaai.modules.auth.application.result.AuthResult;
import xyz.orioportfolio.contaai.modules.auth.application.result.SessionUserResult;
import xyz.orioportfolio.contaai.modules.auth.domain.model.IssuedRefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.port.AccessTokenIssuer;
import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;
import xyz.orioportfolio.contaai.modules.auth.domain.port.TokenPolicy;
import xyz.orioportfolio.contaai.modules.companies.application.result.CompanyResult;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.GetCompanyByIdUseCase;
import xyz.orioportfolio.contaai.modules.users.application.result.UserAccountResult;

/** Pasos comunes a login y refresh: armar el usuario de sesión y emitir el par de tokens. */
@Service
public class SessionIssuer {

	private final GetCompanyByIdUseCase getCompanyById;
	private final AccessTokenIssuer accessTokenIssuer;
	private final RefreshTokenRepository refreshTokenRepository;
	private final TokenPolicy tokenPolicy;

	public SessionIssuer(GetCompanyByIdUseCase getCompanyById, AccessTokenIssuer accessTokenIssuer,
			RefreshTokenRepository refreshTokenRepository, TokenPolicy tokenPolicy) {
		this.getCompanyById = getCompanyById;
		this.accessTokenIssuer = accessTokenIssuer;
		this.refreshTokenRepository = refreshTokenRepository;
		this.tokenPolicy = tokenPolicy;
	}

	/** Usuario de sesión con el nombre de su empresa. */
	public SessionUserResult describe(UserAccountResult account) {
		return SessionUserResult.of(account, companyOf(account));
	}

	/**
	 * Usuario de sesión si puede abrir una: usuario ACTIVE y, salvo el SUPER_ADMIN (sin empresa),
	 * empresa ACTIVE. Vacío en caso contrario.
	 */
	public Optional<SessionUserResult> activeSessionUser(UserAccountResult account) {
		if (!account.active()) {
			return Optional.empty();
		}
		CompanyResult company = companyOf(account);
		if (company != null && !company.active()) {
			return Optional.empty();
		}
		return Optional.of(SessionUserResult.of(account, company));
	}

	/** Emite el access token y crea (y guarda) un refresh token nuevo. */
	public AuthResult open(SessionUserResult user, Instant now) {
		String accessToken = accessTokenIssuer.issue(user.id(), user.role(), user.companyId(),
				user.mustChangePassword(), now);
		IssuedRefreshToken refreshToken = RefreshToken.issue(user.id(), tokenPolicy.refreshTokenTtl(), now);
		refreshTokenRepository.save(refreshToken.token());
		return new AuthResult(accessToken, tokenPolicy.accessTokenTtl().toSeconds(), refreshToken.value(), user);
	}

	private CompanyResult companyOf(UserAccountResult account) {
		return account.companyId() != null ? getCompanyById.execute(account.companyId()) : null;
	}
}
