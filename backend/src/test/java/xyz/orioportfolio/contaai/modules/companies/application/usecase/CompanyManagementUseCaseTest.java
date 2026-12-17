package xyz.orioportfolio.contaai.modules.companies.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import xyz.orioportfolio.contaai.modules.auth.application.usecase.RevokeCompanySessionsUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.command.CreateCompanyAdminCommand;
import xyz.orioportfolio.contaai.modules.companies.application.command.CreateCompanyCommand;
import xyz.orioportfolio.contaai.modules.companies.application.command.UpdateCompanyCommand;
import xyz.orioportfolio.contaai.modules.companies.application.query.ListCompaniesQuery;
import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;
import xyz.orioportfolio.contaai.modules.companies.application.service.AdminCompanyResults;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyNotFoundException;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyTaxIdAlreadyExistsException;
import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;
import xyz.orioportfolio.contaai.modules.companies.domain.model.CompanyStatus;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;
import xyz.orioportfolio.contaai.modules.users.application.command.CreateUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.application.usecase.CountUsersByCompanyUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.CreateUserUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.ListCompanyUsersUseCase;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserEmailAlreadyExistsException;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

/** Casos de uso de companies, con los puertos y los casos de uso de otros módulos mockeados. */
class CompanyManagementUseCaseTest {

	private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");
	private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");

	private CompanyRepository companyRepository;
	private CreateUserUseCase createUser;
	private CountUsersByCompanyUseCase countUsers;
	private RevokeCompanySessionsUseCase revokeCompanySessions;
	private AdminCompanyResults adminCompanyResults;
	private Clock clock;
	private Company company;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		companyRepository = mock(CompanyRepository.class);
		createUser = mock(CreateUserUseCase.class);
		countUsers = mock(CountUsersByCompanyUseCase.class);
		revokeCompanySessions = mock(RevokeCompanySessionsUseCase.class);
		adminCompanyResults = new AdminCompanyResults(countUsers);
		clock = Clock.fixed(NOW, ZoneOffset.UTC);
		company = Company.create("Acme", "Acme S.A.", "20123456789", T0);
		when(companyRepository.findById(company.id())).thenReturn(Optional.of(company));
		when(companyRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(countUsers.execute(anyCollection())).thenAnswer(invocation -> {
			Map<UUID, Long> counts = new HashMap<>();
			((Collection<UUID>) invocation.getArgument(0)).forEach(id -> counts.put(id, 2L));
			return counts;
		});
	}

	@Test
	void createCompany_creaLaEmpresaYSuAdmin() {
		CreateCompanyUseCase useCase = new CreateCompanyUseCase(companyRepository, createUser, clock);

		AdminCompanyResult result = useCase.execute(new CreateCompanyCommand("Beta", null, " 20999999991 ", "Ana",
				"ana@beta.com", "inicial123"));

		ArgumentCaptor<CreateUserCommand> admin = ArgumentCaptor.forClass(CreateUserCommand.class);
		verify(createUser).execute(admin.capture());
		assertThat(admin.getValue()).isEqualTo(
				new CreateUserCommand(result.id(), "Ana", "ana@beta.com", "ADMIN", "inicial123"));
		assertThat(result.name()).isEqualTo("Beta");
		assertThat(result.taxIdentifier()).isEqualTo("20999999991");
		assertThat(result.status()).isEqualTo("ACTIVE");
		assertThat(result.userCount()).isEqualTo(1);
		assertThat(result.createdAt()).isEqualTo(NOW);
	}

	@Test
	void createCompany_siFallaElAdmin_propagaLaExcepcion() {
		when(createUser.execute(any())).thenThrow(new UserEmailAlreadyExistsException("ana@beta.com"));
		CreateCompanyUseCase useCase = new CreateCompanyUseCase(companyRepository, createUser, clock);

		assertThatThrownBy(() -> useCase.execute(
				new CreateCompanyCommand("Beta", null, null, "Ana", "ana@beta.com", "inicial123")))
				.isInstanceOf(UserEmailAlreadyExistsException.class);
	}

	@Test
	void createCompany_conIdentificadorFiscalRepetido_falla409() {
		when(companyRepository.existsByTaxIdentifier("20123456789")).thenReturn(true);
		CreateCompanyUseCase useCase = new CreateCompanyUseCase(companyRepository, createUser, clock);

		assertThatThrownBy(() -> useCase.execute(
				new CreateCompanyCommand("Beta", null, "20123456789", "Ana", "ana@beta.com", "inicial123")))
				.isInstanceOf(CompanyTaxIdAlreadyExistsException.class)
				.extracting("code").isEqualTo("COMPANY_TAX_ID_ALREADY_EXISTS");
		verify(companyRepository, never()).save(any());
		verifyNoInteractions(createUser);
	}

	@Test
	void listCompanies_agregaLaCantidadDeUsuarios() {
		PageQuery page = new PageQuery(0, 20);
		when(companyRepository.search("acme", page)).thenReturn(PageResult.of(List.of(company), page, 1));

		PageResult<AdminCompanyResult> result = new ListCompaniesUseCase(companyRepository, adminCompanyResults)
				.execute(new ListCompaniesQuery("acme", page));

		assertThat(result.content()).singleElement().satisfies(item -> {
			assertThat(item.id()).isEqualTo(company.id());
			assertThat(item.userCount()).isEqualTo(2);
		});
		verify(countUsers).execute(List.of(company.id()));
	}

	@Test
	void getAdminCompany_inexistente_es404() {
		GetAdminCompanyUseCase useCase = new GetAdminCompanyUseCase(companyRepository, adminCompanyResults);

		assertThatThrownBy(() -> useCase.execute(UUID.randomUUID()))
				.isInstanceOf(CompanyNotFoundException.class)
				.extracting("code").isEqualTo("COMPANY_NOT_FOUND");
	}

	@Test
	void updateCompany_parcial_soloCambiaLoInformado() {
		AdminCompanyResult result = new UpdateCompanyUseCase(companyRepository, adminCompanyResults, clock)
				.execute(new UpdateCompanyCommand(company.id(), "Acme Perú", null, null));

		assertThat(result.name()).isEqualTo("Acme Perú");
		assertThat(result.legalName()).isEqualTo("Acme S.A.");
		assertThat(result.taxIdentifier()).isEqualTo("20123456789");
		verify(companyRepository, never()).existsByTaxIdentifier(any());
	}

	@Test
	void updateCompany_conElMismoIdentificador_noLoValida() {
		AdminCompanyResult result = new UpdateCompanyUseCase(companyRepository, adminCompanyResults, clock)
				.execute(new UpdateCompanyCommand(company.id(), null, "Acme S.A.C.", "20123456789"));

		assertThat(result.legalName()).isEqualTo("Acme S.A.C.");
		verify(companyRepository, never()).existsByTaxIdentifier(any());
	}

	@Test
	void updateCompany_conIdentificadorDeOtraEmpresa_falla409() {
		when(companyRepository.existsByTaxIdentifier("20999999991")).thenReturn(true);
		UpdateCompanyUseCase useCase = new UpdateCompanyUseCase(companyRepository, adminCompanyResults, clock);

		assertThatThrownBy(() -> useCase.execute(new UpdateCompanyCommand(company.id(), null, null, "20999999991")))
				.isInstanceOf(CompanyTaxIdAlreadyExistsException.class);
		verify(companyRepository, never()).save(any());
	}

	@Test
	void suspendCompany_suspendeYRevocaLasSesiones() {
		AdminCompanyResult result = new SuspendCompanyUseCase(companyRepository, revokeCompanySessions,
				adminCompanyResults, clock).execute(company.id());

		assertThat(result.status()).isEqualTo("SUSPENDED");
		verify(revokeCompanySessions).execute(company.id());
	}

	@Test
	void activateCompany_reactiva() {
		company.suspend(T0);

		AdminCompanyResult result = new ActivateCompanyUseCase(companyRepository, adminCompanyResults, clock)
				.execute(company.id());

		assertThat(result.status()).isEqualTo(CompanyStatus.ACTIVE.name());
	}

	@Test
	void createCompanyAdmin_creaUnAdminEnLaEmpresa() {
		UserResult admin = new UserResult(UUID.randomUUID(), company.id(), "Beto", "beto@acme.com", "ADMIN",
				"ACTIVE", true, NOW);
		when(createUser.execute(new CreateUserCommand(company.id(), "Beto", "beto@acme.com", "ADMIN", "inicial123")))
				.thenReturn(admin);

		UserResult result = new CreateCompanyAdminUseCase(companyRepository, createUser)
				.execute(new CreateCompanyAdminCommand(company.id(), "Beto", "beto@acme.com", "inicial123"));

		assertThat(result).isEqualTo(admin);
	}

	@Test
	void createCompanyAdmin_empresaInexistente_es404() {
		CreateCompanyAdminUseCase useCase = new CreateCompanyAdminUseCase(companyRepository, createUser);

		assertThatThrownBy(() -> useCase.execute(
				new CreateCompanyAdminCommand(UUID.randomUUID(), "Beto", "beto@acme.com", "inicial123")))
				.isInstanceOf(CompanyNotFoundException.class);
		verifyNoInteractions(createUser);
	}

	@Test
	void getCompanyUsers_empresaInexistente_es404() {
		ListCompanyUsersUseCase listCompanyUsers = mock(ListCompanyUsersUseCase.class);
		GetCompanyUsersUseCase useCase = new GetCompanyUsersUseCase(companyRepository, listCompanyUsers);

		assertThatThrownBy(() -> useCase.execute(UUID.randomUUID())).isInstanceOf(CompanyNotFoundException.class);
		verifyNoInteractions(listCompanyUsers);
	}
}
