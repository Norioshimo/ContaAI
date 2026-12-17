package xyz.orioportfolio.contaai.shared.security;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import xyz.orioportfolio.contaai.shared.exception.UnauthorizedException;

/** Obtiene el {@link CurrentUser} de los claims del JWT de la petición en curso. */
@Component
public class CurrentUserProvider {

	public static final String CLAIM_ROLE = "role";
	public static final String CLAIM_COMPANY_ID = "cid";
	public static final String CLAIM_MUST_CHANGE_PASSWORD = "pwd";

	public CurrentUser get() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (!(authentication instanceof JwtAuthenticationToken token)) {
			throw new UnauthorizedException("UNAUTHORIZED", "Se requiere autenticación.");
		}
		Jwt jwt = token.getToken();
		String companyId = jwt.getClaimAsString(CLAIM_COMPANY_ID);
		return new CurrentUser(UUID.fromString(jwt.getSubject()), jwt.getClaimAsString(CLAIM_ROLE),
				companyId != null ? UUID.fromString(companyId) : null);
	}
}
