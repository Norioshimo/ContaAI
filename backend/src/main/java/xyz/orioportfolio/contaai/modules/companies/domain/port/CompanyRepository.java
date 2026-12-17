package xyz.orioportfolio.contaai.modules.companies.domain.port;

import java.util.Optional;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

public interface CompanyRepository {

	Company save(Company company);

	Optional<Company> findById(UUID id);

	boolean existsByTaxIdentifier(String taxIdentifier);

	/**
	 * Página de empresas ordenadas por nombre.
	 *
	 * @param q texto a buscar en nombre, razón social o identificador fiscal (sin distinguir mayúsculas);
	 *          null o en blanco devuelve todas
	 */
	PageResult<Company> search(String q, PageQuery page);
}
