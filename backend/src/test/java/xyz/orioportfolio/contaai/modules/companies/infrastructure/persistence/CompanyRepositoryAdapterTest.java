package xyz.orioportfolio.contaai.modules.companies.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import xyz.orioportfolio.contaai.TestcontainersConfig;
import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;
import xyz.orioportfolio.contaai.modules.companies.domain.model.CompanyStatus;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ TestcontainersConfig.class, CompanyRepositoryAdapter.class })
class CompanyRepositoryAdapterTest {

	@Autowired
	private CompanyRepositoryAdapter adapter;

	@Test
	void guardaYBuscaPorId() {
		Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
		Company company = Company.restore(UUID.randomUUID(), "Acme", "Acme S.A.", "20123456789",
				CompanyStatus.SUSPENDED, now, now);

		adapter.save(company);

		Company found = adapter.findById(company.id()).orElseThrow();
		assertThat(found.name()).isEqualTo("Acme");
		assertThat(found.legalName()).isEqualTo("Acme S.A.");
		assertThat(found.taxIdentifier()).isEqualTo("20123456789");
		assertThat(found.status()).isEqualTo(CompanyStatus.SUSPENDED);
		assertThat(found.isActive()).isFalse();
	}

	@Test
	void findById_inexistente_devuelveVacio() {
		assertThat(adapter.findById(UUID.randomUUID())).isEmpty();
	}
}
