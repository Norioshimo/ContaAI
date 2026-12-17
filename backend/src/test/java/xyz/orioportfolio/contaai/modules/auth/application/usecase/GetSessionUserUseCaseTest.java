package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.POLICY;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.account;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.company;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.auth.application.result.SessionUserResult;
import xyz.orioportfolio.contaai.modules.auth.application.service.SessionIssuer;
import xyz.orioportfolio.contaai.modules.auth.domain.port.AccessTokenIssuer;
import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.GetCompanyByIdUseCase;
import xyz.orioportfolio.contaai.modules.users.application.result.UserAccountResult;
import xyz.orioportfolio.contaai.modules.users.application.usecase.GetUserAccountUseCase;

class GetSessionUserUseCaseTest {

	private final GetUserAccountUseCase getUserAccount = mock(GetUserAccountUseCase.class);
	private final GetCompanyByIdUseCase getCompanyById = mock(GetCompanyByIdUseCase.class);
	private final GetSessionUserUseCase useCase = new GetSessionUserUseCase(getUserAccount,
			new SessionIssuer(getCompanyById, mock(AccessTokenIssuer.class), mock(RefreshTokenRepository.class),
					POLICY));

	@Test
	void usuarioDeEmpresa_incluyeElNombreDeLaEmpresa() {
		UUID companyId = UUID.randomUUID();
		UserAccountResult account = account(companyId, true, true);
		when(getUserAccount.execute(account.id())).thenReturn(account);
		when(getCompanyById.execute(companyId)).thenReturn(company(companyId, true));

		SessionUserResult user = useCase.execute(account.id());

		assertThat(user.id()).isEqualTo(account.id());
		assertThat(user.email()).isEqualTo("ana@acme.com");
		assertThat(user.role()).isEqualTo("ADMIN");
		assertThat(user.companyId()).isEqualTo(companyId);
		assertThat(user.companyName()).isEqualTo("Acme");
		assertThat(user.mustChangePassword()).isTrue();
	}

	@Test
	void superAdmin_sinEmpresa() {
		UserAccountResult account = account(null, true, false);
		when(getUserAccount.execute(account.id())).thenReturn(account);

		SessionUserResult user = useCase.execute(account.id());

		assertThat(user.companyId()).isNull();
		assertThat(user.companyName()).isNull();
	}
}
