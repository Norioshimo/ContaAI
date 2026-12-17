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
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ TestcontainersConfig.class, CompanyRepositoryAdapter.class })
class CompanyRepositoryAdapterTest {

	private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.MICROS);

	@Autowired
	private CompanyRepositoryAdapter adapter;

	@Test
	void guardaYBuscaPorId() {
		Company company = Company.restore(UUID.randomUUID(), "Acme", "Acme S.A.", "20123456789",
				CompanyStatus.SUSPENDED, NOW, NOW);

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

	@Test
	void guardaLosCambiosDeUnaEmpresaExistente() {
		Company company = adapter.save(Company.create("Acme", null, null, NOW));

		company.rename("Acme Perú", NOW);
		company.suspend(NOW);
		adapter.save(company);

		Company found = adapter.findById(company.id()).orElseThrow();
		assertThat(found.name()).isEqualTo("Acme Perú");
		assertThat(found.status()).isEqualTo(CompanyStatus.SUSPENDED);
	}

	@Test
	void existsByTaxIdentifier() {
		adapter.save(Company.create("Acme", null, "20999999991", NOW));

		assertThat(adapter.existsByTaxIdentifier("20999999991")).isTrue();
		assertThat(adapter.existsByTaxIdentifier("20999999992")).isFalse();
	}

	@Test
	void search_filtraPorTextoYPagina() {
		adapter.save(Company.create("Zeta Contadores", "Zeta S.A.C.", "20888888881", NOW));
		adapter.save(Company.create("Alfa Servicios", "Servicios Zeta", "20888888882", NOW));
		adapter.save(Company.create("Beta Consultores", null, "20888888883", NOW));

		PageResult<Company> zeta = adapter.search("  zETA ", new PageQuery(0, 10));
		assertThat(zeta.content()).extracting(Company::name).containsExactly("Alfa Servicios", "Zeta Contadores");
		assertThat(zeta.totalElements()).isEqualTo(2);

		PageResult<Company> byTaxId = adapter.search("88883", new PageQuery(0, 10));
		assertThat(byTaxId.content()).extracting(Company::name).containsExactly("Beta Consultores");

		PageResult<Company> firstPage = adapter.search(null, new PageQuery(0, 2));
		assertThat(firstPage.content()).hasSize(2);
		assertThat(firstPage.totalElements()).isGreaterThanOrEqualTo(3);
		assertThat(firstPage.totalPages()).isEqualTo((int) Math.ceil(firstPage.totalElements() / 2.0));
	}
}
