package xyz.orioportfolio.contaai.modules.companies.domain.port;

import java.util.Optional;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;

public interface CompanyRepository {

	Company save(Company company);

	Optional<Company> findById(UUID id);
}
