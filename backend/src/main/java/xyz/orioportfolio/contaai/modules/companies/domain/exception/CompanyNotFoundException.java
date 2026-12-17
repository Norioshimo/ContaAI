package xyz.orioportfolio.contaai.modules.companies.domain.exception;

import java.util.UUID;

import xyz.orioportfolio.contaai.shared.exception.NotFoundException;

public class CompanyNotFoundException extends NotFoundException {

	public CompanyNotFoundException(UUID id) {
		super("COMPANY_NOT_FOUND", "No existe la empresa " + id + ".");
	}
}
