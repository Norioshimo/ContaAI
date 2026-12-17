package xyz.orioportfolio.contaai.modules.users.application.usecase;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

/**
 * Nombres de los usuarios pedidos, en una sola consulta. Lo usan otros módulos para mostrar quién hizo algo
 * (p. ej. quién cargó un documento). Los ids que no existen no aparecen en el mapa.
 */
@Service
public class GetUserNamesUseCase {

	private final UserRepository userRepository;

	public GetUserNamesUseCase(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public Map<UUID, String> execute(Set<UUID> userIds) {
		if (userIds == null || userIds.isEmpty()) {
			return Map.of();
		}
		return userRepository.findNamesByIds(userIds);
	}
}
