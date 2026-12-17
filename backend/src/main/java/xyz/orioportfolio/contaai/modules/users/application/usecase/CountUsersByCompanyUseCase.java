package xyz.orioportfolio.contaai.modules.users.application.usecase;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

/** Cantidad de usuarios de cada empresa pedida, en una sola consulta (las que no tienen usuarios dan 0). */
@Service
public class CountUsersByCompanyUseCase {

	private final UserRepository userRepository;

	public CountUsersByCompanyUseCase(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public Map<UUID, Long> execute(Collection<UUID> companyIds) {
		Map<UUID, Long> counts = new HashMap<>(userRepository.countByCompanyIds(companyIds));
		companyIds.forEach(id -> counts.putIfAbsent(id, 0L));
		return counts;
	}
}
