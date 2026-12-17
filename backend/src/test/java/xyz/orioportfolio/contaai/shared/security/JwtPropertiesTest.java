package xyz.orioportfolio.contaai.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

/** El contexto (y por lo tanto el backend) no arranca sin un JWT_SECRET válido. */
class JwtPropertiesTest {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withUserConfiguration(JwtConfig.class);

	@Test
	void sinSecreto_noArranca() {
		runner.run(context -> assertThat(context).hasFailed());
	}

	@Test
	void secretoVacio_noArranca() {
		runner.withPropertyValues("app.jwt.secret=")
				.run(context -> assertThat(context).hasFailed());
	}

	@Test
	void secretoDeMenosDe32Bytes_noArranca() {
		String shortSecret = Base64.getEncoder().encodeToString(new byte[31]);
		runner.withPropertyValues("app.jwt.secret=" + shortSecret)
				.run(context -> assertThat(context).hasFailed());
	}

	@Test
	void secretoQueNoEsBase64_noArranca() {
		runner.withPropertyValues("app.jwt.secret=esto no es base64 pero es bastante largo!!")
				.run(context -> assertThat(context).hasFailed());
	}

	@Test
	void secretoDe32Bytes_arrancaConEncoderYDecoder() {
		String secret = Base64.getEncoder().encodeToString(new byte[32]);
		runner.withPropertyValues("app.jwt.secret=" + secret)
				.run(context -> {
					assertThat(context).hasNotFailed();
					assertThat(context).hasSingleBean(JwtEncoder.class);
					assertThat(context).hasSingleBean(JwtDecoder.class);
				});
	}
}
