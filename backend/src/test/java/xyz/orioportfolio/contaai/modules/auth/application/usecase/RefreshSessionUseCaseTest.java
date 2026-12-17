package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.CLOCK;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.NOW;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.POLICY;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.account;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.company;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import xyz.orioportfolio.contaai.modules.auth.application.command.RefreshSessionCommand;
import xyz.orioportfolio.contaai.modules.auth.application.result.AuthResult;
import xyz.orioportfolio.contaai.modules.auth.application.service.SessionIssuer;
import xyz.orioportfolio.contaai.modules.auth.domain.exception.InvalidRefreshTokenException;
import xyz.orioportfolio.contaai.modules.auth.domain.model.IssuedRefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.port.AccessTokenIssuer;
import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.GetCompanyByIdUseCase;
import xyz.orioportfolio.contaai.modules.users.application.result.UserAccountResult;
import xyz.orioportfolio.contaai.modules.users.application.usecase.GetUserAccountUseCase;

class RefreshSessionUseCaseTest {

	private RefreshTokenRepository refreshTokenRepository;
	private GetUserAccountUseCase getUserAccount;
	private GetCompanyByIdUseCase getCompanyById;
	private RefreshSessionUseCase useCase;

	private UUID companyId;
	private UserAccountResult account;

	@BeforeEach
	void setUp() {
		refreshTokenRepository = mock(RefreshTokenRepository.class);
		getUserAccount = mock(GetUserAccountUseCase.class);
		getCompanyById = mock(GetCompanyByIdUseCase.class);
		AccessTokenIssuer accessTokenIssuer = mock(AccessTokenIssuer.class);
		when(accessTokenIssuer.issue(any(), anyString(), any(), anyBoolean(), any())).thenReturn("jwt");
		useCase = new RefreshSessionUseCase(refreshTokenRepository, getUserAccount,
				new SessionIssuer(getCompanyById, accessTokenIssuer, refreshTokenRepository, POLICY), CLOCK);

		companyId = UUID.randomUUID();
		account = account(companyId, true, false);
		when(getUserAccount.execute(account.id())).thenReturn(account);
		when(getCompanyById.execute(companyId)).thenReturn(company(companyId, true));
	}

	@Test
	void tokenValido_revocaElUsadoYEmiteOtro() {
		IssuedRefreshToken old = stored(RefreshToken.issue(account.id(), POLICY.refreshTokenTtl(), NOW.minusSeconds(60)));

		AuthResult result = useCase.execute(new RefreshSessionCommand(old.value()));

		assertThat(result.accessToken()).isEqualTo("jwt");
		assertThat(result.refreshToken()).isNotEqualTo(old.value());
		assertThat(old.token().revokedAt()).isEqualTo(NOW);

		ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
		verify(refreshTokenRepository, times(2)).save(saved.capture());
		List<RefreshToken> tokens = saved.getAllValues();
		assertThat(tokens.get(0)).isSameAs(old.token());
		assertThat(tokens.get(1).tokenHash()).isEqualTo(RefreshToken.hash(result.refreshToken()));
	}

	@Test
	void sinToken_lanzaInvalidRefreshToken() {
		assertInvalid(null);
		assertInvalid("  ");
	}

	@Test
	void tokenDesconocido_lanzaInvalidRefreshToken() {
		when(refreshTokenRepository.findByHash(any())).thenReturn(Optional.empty());

		assertInvalid("desconocido");
	}

	@Test
	void tokenRevocado_lanzaInvalidRefreshToken() {
		IssuedRefreshToken issued = stored(RefreshToken.issue(account.id(), POLICY.refreshTokenTtl(), NOW));
		issued.token().revoke(NOW);

		assertInvalid(issued.value());
	}

	@Test
	void tokenVencido_lanzaInvalidRefreshToken() {
		IssuedRefreshToken issued = stored(RefreshToken.issue(account.id(), Duration.ofDays(7),
				NOW.minus(Duration.ofDays(8))));

		assertInvalid(issued.value());
	}

	@Test
	void usuarioDeshabilitado_lanzaInvalidRefreshToken() {
		UserAccountResult disabled = account(companyId, false, false);
		when(getUserAccount.execute(disabled.id())).thenReturn(disabled);
		IssuedRefreshToken issued = stored(RefreshToken.issue(disabled.id(), POLICY.refreshTokenTtl(), NOW));

		assertInvalid(issued.value());
	}

	@Test
	void empresaSuspendida_lanzaInvalidRefreshToken() {
		when(getCompanyById.execute(companyId)).thenReturn(company(companyId, false));
		IssuedRefreshToken issued = stored(RefreshToken.issue(account.id(), POLICY.refreshTokenTtl(), NOW));

		assertInvalid(issued.value());
	}

	private IssuedRefreshToken stored(IssuedRefreshToken issued) {
		when(refreshTokenRepository.findByHash(issued.token().tokenHash())).thenReturn(Optional.of(issued.token()));
		return issued;
	}

	private void assertInvalid(String token) {
		assertThatThrownBy(() -> useCase.execute(new RefreshSessionCommand(token)))
				.isInstanceOf(InvalidRefreshTokenException.class)
				.extracting("code").isEqualTo("INVALID_REFRESH_TOKEN");
		verify(refreshTokenRepository, never()).save(any());
	}
}
