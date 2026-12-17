package xyz.orioportfolio.contaai.shared.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * CORS para el frontend. Los orígenes permitidos salen de CORS_ALLOWED_ORIGINS
 * (lista separada por comas); si la variable no está, no se permite ningún origen.
 *
 * <p>Se declara como {@link CorsConfigurationSource} para que lo aplique el filtro de Spring Security:
 * así los 401 y 403 que no llegan a un controller también llevan las cabeceras CORS y el frontend
 * puede leerlos (por ejemplo, para renovar un access token vencido).
 */
@Configuration(proxyBeanMethods = false)
public class CorsConfig {

	@Bean
	CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") String allowedOrigins) {
		CorsConfiguration cors = new CorsConfiguration();
		cors.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
				.map(String::trim)
				.filter(origin -> !origin.isEmpty())
				.toList());
		cors.setAllowedMethods(List.of("GET", "POST", "PATCH", "PUT", "DELETE"));
		cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		cors.setAllowCredentials(true);
		cors.setMaxAge(1800L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", cors);
		return source;
	}
}
