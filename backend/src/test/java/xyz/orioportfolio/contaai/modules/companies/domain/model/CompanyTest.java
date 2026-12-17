package xyz.orioportfolio.contaai.modules.companies.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class CompanyTest {

	private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");
	private static final Instant T1 = Instant.parse("2026-02-01T00:00:00Z");

	@Test
	void create_quedaActivaConIdYTextosNormalizados() {
		Company company = Company.create("  Acme  ", " ", " 20123456789 ", T0);

		assertThat(company.id()).isNotNull();
		assertThat(company.name()).isEqualTo("Acme");
		assertThat(company.legalName()).isNull();
		assertThat(company.taxIdentifier()).isEqualTo("20123456789");
		assertThat(company.status()).isEqualTo(CompanyStatus.ACTIVE);
		assertThat(company.isActive()).isTrue();
		assertThat(company.createdAt()).isEqualTo(T0);
		assertThat(company.updatedAt()).isEqualTo(T0);
	}

	@Test
	void create_sinNombre_falla() {
		assertThatThrownBy(() -> Company.create(" ", null, null, T0)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> Company.create(null, null, null, T0)).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void rename_cambiaElNombreYLaFecha() {
		Company company = Company.create("Acme", null, null, T0);

		company.rename("Acme Perú", T1);

		assertThat(company.name()).isEqualTo("Acme Perú");
		assertThat(company.updatedAt()).isEqualTo(T1);
		assertThatThrownBy(() -> company.rename("", T1)).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void updateLegalData_reemplazaYBorraConBlanco() {
		Company company = Company.create("Acme", "Acme S.A.", "20123456789", T0);

		company.updateLegalData("Acme S.A.C.", "", T1);

		assertThat(company.legalName()).isEqualTo("Acme S.A.C.");
		assertThat(company.taxIdentifier()).isNull();
		assertThat(company.updatedAt()).isEqualTo(T1);
	}

	@Test
	void suspendYActivate_cambianElEstado() {
		Company company = Company.create("Acme", null, null, T0);

		company.suspend(T1);
		assertThat(company.status()).isEqualTo(CompanyStatus.SUSPENDED);
		assertThat(company.isActive()).isFalse();
		assertThat(company.updatedAt()).isEqualTo(T1);

		company.suspend(T1);
		assertThat(company.status()).isEqualTo(CompanyStatus.SUSPENDED);

		company.activate(T1);
		assertThat(company.isActive()).isTrue();
	}
}
