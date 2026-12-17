package xyz.orioportfolio.contaai.modules.users.presentation.dto;

/** Reglas de validación compartidas por los requests de usuarios (el frontend las replica en Zod). */
final class UserRequestRules {

	/** Roles asignables dentro de una empresa (nunca SUPER_ADMIN). */
	static final String ROLE = "ADMIN|MANAGER|USER";
	static final String ROLE_MESSAGE = "debe ser ADMIN, MANAGER o USER";

	/** Misma política de contraseña que SPEC 02. */
	static final String PASSWORD = "^(?=.*[A-Za-z])(?=.*\\d).+$";
	static final String PASSWORD_MESSAGE = "debe contener al menos una letra y un número";

	static final String NOT_BLANK = "(?s).*\\S.*";
	static final String NOT_BLANK_MESSAGE = "no debe estar en blanco";

	private UserRequestRules() {
	}
}
