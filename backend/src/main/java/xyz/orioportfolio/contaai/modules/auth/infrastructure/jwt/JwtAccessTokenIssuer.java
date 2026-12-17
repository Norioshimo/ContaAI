package xyz.orioportfolio.contaai.modules.auth.infrastructure.jwt;

import java.time.Instant;
import java.util.UUID;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import xyz.orioportfolio.contaai.modules.auth.domain.port.AccessTokenIssuer;
import xyz.orioportfolio.contaai.modules.auth.domain.port.TokenPolicy;
import xyz.orioportfolio.contaai.modules.auth.infrastructure.config.AuthProperties;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;

/**
 * Emite el access token con el JwtEncoder (HS256) de shared/security. Claims: sub, role, cid
 * (se omite para el SUPER_ADMIN, que no tiene empresa), iat, exp y pwd (solo si debe cambiar la contraseña).
 */
@Component
@EnableConfigurationProperties(AuthProperties.class)
public class JwtAccessTokenIssuer implements AccessTokenIssuer {

	private final JwtEncoder jwtEncoder;
	private final TokenPolicy tokenPolicy;

	public JwtAccessTokenIssuer(JwtEncoder jwtEncoder, TokenPolicy tokenPolicy) {
		this.jwtEncoder = jwtEncoder;
		this.tokenPolicy = tokenPolicy;
	}

	@Override
	public String issue(UUID userId, String role, UUID companyId, boolean mustChangePassword, Instant now) {
		JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
				.subject(userId.toString())
				.claim(CurrentUserProvider.CLAIM_ROLE, role)
				.issuedAt(now)
				.expiresAt(now.plus(tokenPolicy.accessTokenTtl()));
		if (companyId != null) {
			claims.claim(CurrentUserProvider.CLAIM_COMPANY_ID, companyId.toString());
		}
		if (mustChangePassword) {
			claims.claim(CurrentUserProvider.CLAIM_MUST_CHANGE_PASSWORD, true);
		}
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
	}
}
