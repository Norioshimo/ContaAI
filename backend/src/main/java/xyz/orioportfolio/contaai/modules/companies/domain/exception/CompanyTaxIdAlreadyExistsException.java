package xyz.orioportfolio.contaai.modules.companies.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.ConflictException;

public class CompanyTaxIdAlreadyExistsException extends ConflictException {

	public CompanyTaxIdAlreadyExistsException(String taxIdentifier) {
		super("COMPANY_TAX_ID_ALREADY_EXISTS", "Ya existe una empresa con el identificador fiscal " + taxIdentifier + ".");
	}
}
