package xyz.orioportfolio.contaai.modules.companies.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.companies.application.result.CompanyResult;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyNotFoundException;
import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;
import xyz.orioportfolio.contaai.modules.companies.domain.model.CompanyStatus;
import xyz.orioportfolio.contaai.modules.companies.domain.port.CompanyRepository;

class GetCompanyByIdUseCaseTest {

	private final CompanyRepository companyRepository = mock(CompanyRepository.class);
	private final GetCompanyByIdUseCase useCase = new GetCompanyByIdUseCase(companyRepository);

	@Test
	void existente_devuelveNombreYEstado() {
		Instant t = Instant.parse("2026-01-01T00:00:00Z");
		Company company = Company.restore(UUID.randomUUID(), "Acme", null, null, CompanyStatus.SUSPENDED, t, t);
		when(companyRepository.findById(company.id())).thenReturn(Optional.of(company));

		CompanyResult result = useCase.execute(company.id());

		assertThat(result.name()).isEqualTo("Acme");
		assertThat(result.status()).isEqualTo("SUSPENDED");
		assertThat(result.active()).isFalse();
	}

	@Test
	void inexistente_lanzaCompanyNotFound() {
		UUID id = UUID.randomUUID();
		when(companyRepository.findById(id)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> useCase.execute(id)).isInstanceOf(CompanyNotFoundException.class)
				.extracting("code").isEqualTo("COMPANY_NOT_FOUND");
	}
}
