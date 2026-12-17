package xyz.orioportfolio.contaai;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * PostgreSQL con pgvector en un contenedor efímero para las pruebas de integración.
 * Con @ServiceConnection, Spring usa este contenedor en lugar de la base del .env,
 * así que las pruebas no tocan contaai-postgres. Requiere Docker encendido.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

	static final DockerImageName PGVECTOR = DockerImageName.parse("pgvector/pgvector:pg18")
			.asCompatibleSubstituteFor("postgres");

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {
		return new PostgreSQLContainer(PGVECTOR);
	}
}
