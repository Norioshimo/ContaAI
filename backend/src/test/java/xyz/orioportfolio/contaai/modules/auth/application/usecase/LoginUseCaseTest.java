package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.CLOCK;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.NOW;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.POLICY;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.account;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.company;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import xyz.orioportfolio.contaai.modules.auth.application.command.LoginCommand;
import xyz.orioportfolio.contaai.modules.auth.application.result.AuthResult;
import xyz.orioportfolio.contaai.modules.auth.application.service.SessionIssuer;
import xyz.orioportfolio.contaai.modules.auth.domain.exception.InvalidCredentialsException;
import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.port.AccessTokenIssuer;
import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.GetCompanyByIdUseCase;
import xyz.orioportfolio.contaai.modules.users.application.result.UserAccountResult;
import xyz.orioportfolio.contaai.modules.users.application.usecase.VerifyCredentialsUseCase;

class LoginUseCaseTest {

	private static final LoginCommand COMMAND = new LoginCommand("ana@acme.com", "secreta1");

	private VerifyCredentialsUseCase verifyCredentials;
	private GetCompanyByIdUseCase getCompanyById;
	private AccessTokenIssuer accessTokenIssuer;
	private RefreshTokenRepository refreshTokenRepository;
	private LoginUseCase useCase;

	@BeforeEach
	void setUp() {
		verifyCredentials = mock(VerifyCredentialsUseCase.class);
		getCompanyById = mock(GetCompanyByIdUseCase.class);
		accessTokenIssuer = mock(AccessTokenIssuer.class);
		refreshTokenRepository = mock(RefreshTokenRepository.class);
		when(accessTokenIssuer.issue(any(), anyString(), any(), anyBoolean(), any())).thenReturn("jwt");
		SessionIssuer sessionIssuer = new SessionIssuer(getCompanyById, accessTokenIssuer, refreshTokenRepository,
				POLICY);
		useCase = new LoginUseCase(verifyCredentials, sessionIssuer, CLOCK);
	}

	@Test
	void credencialesValidas_emiteAccessTokenYGuardaElHashDelRefreshToken() {
		UUID companyId = UUID.randomUUID();
		UserAccountResult account = account(companyId, true, true);
		when(verifyCredentials.execute("ana@acme.com", "secreta1")).thenReturn(Optional.of(account));
		when(getCompanyById.execute(companyId)).thenReturn(company(companyId, true));

		AuthResult result = useCase.execute(COMMAND);

		assertThat(result.accessToken()).isEqualTo("jwt");
		assertThat(result.expiresIn()).isEqualTo(900);
		assertThat(result.user().companyName()).isEqualTo("Acme");
		assertThat(result.user().mustChangePassword()).isTrue();
		verify(accessTokenIssuer).issue(account.id(), "ADMIN", companyId, true, NOW);

		ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
		verify(refreshTokenRepository).save(saved.capture());
		assertThat(saved.getValue().tokenHash()).isEqualTo(RefreshToken.hash(result.refreshToken()));
		assertThat(saved.getValue().userId()).isEqualTo(account.id());
		assertThat(saved.getValue().expiresAt()).isEqualTo(NOW.plus(POLICY.refreshTokenTtl()));
	}

	@Test
	void superAdmin_noConsultaEmpresa() {
		UserAccountResult account = account(null, true, false);
		when(verifyCredentials.execute("ana@acme.com", "secreta1")).thenReturn(Optional.of(account));

		AuthResult result = useCase.execute(COMMAND);

		assertThat(result.user().companyId()).isNull();
		assertThat(result.user().companyName()).isNull();
		verifyNoInteractions(getCompanyById);
		verify(accessTokenIssuer).issue(account.id(), "SUPER_ADMIN", null, false, NOW);
	}

	@Test
	void credencialesIncorrectas_lanzaInvalidCredentials() {
		when(verifyCredentials.execute("ana@acme.com", "secreta1")).thenReturn(Optional.empty());

		assertInvalidCredentials();
	}

	@Test
	void usuarioDeshabilitado_lanzaInvalidCredentials() {
		when(verifyCredentials.execute("ana@acme.com", "secreta1"))
				.thenReturn(Optional.of(account(UUID.randomUUID(), false, false)));

		assertInvalidCredentials();
	}

	@Test
	void empresaSuspendida_lanzaInvalidCredentials() {
		UUID companyId = UUID.randomUUID();
		when(verifyCredentials.execute("ana@acme.com", "secreta1"))
				.thenReturn(Optional.of(account(companyId, true, false)));
		when(getCompanyById.execute(companyId)).thenReturn(company(companyId, false));

		assertInvalidCredentials();
	}

	private void assertInvalidCredentials() {
		assertThatThrownBy(() -> useCase.execute(COMMAND))
				.isInstanceOf(InvalidCredentialsException.class)
				.hasMessage("Credenciales inválidas")
				.extracting("code").isEqualTo("INVALID_CREDENTIALS");
		verify(refreshTokenRepository, never()).save(any());
		verifyNoInteractions(accessTokenIssuer);
	}
}
