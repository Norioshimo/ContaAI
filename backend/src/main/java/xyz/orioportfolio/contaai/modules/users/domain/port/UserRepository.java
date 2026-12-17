package xyz.orioportfolio.contaai.modules.users.domain.port;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

/**
 * Los casos de uso de gestión de una empresa buscan siempre con su {@code companyId}.
 * {@link #findById(UUID)} y {@link #findByEmail(String)} sin empresa son solo para el módulo auth.
 */
public interface UserRepository {

	User save(User user);

	Optional<User> findById(UUID id);

	/** Busca por email sin distinguir mayúsculas. */
	Optional<User> findByEmail(String email);

	/** Usuario de la empresa indicada; vacío si no existe o es de otra empresa. */
	Optional<User> findByIdAndCompanyId(UUID id, UUID companyId);

	/** Sin distinguir mayúsculas, en todas las empresas (el email es único en la plataforma). */
	boolean existsByEmail(String email);

	/** Página de usuarios de una empresa, ordenados por nombre. */
	PageResult<User> search(UUID companyId, UserSearchFilter filter, PageQuery page);

	/** Todos los usuarios de una empresa, ordenados por nombre. */
	List<User> findAllByCompanyId(UUID companyId);

	/** Cantidad de usuarios por empresa en una sola consulta; las empresas sin usuarios no aparecen. */
	Map<UUID, Long> countByCompanyIds(Collection<UUID> companyIds);

	/** Nombre de cada usuario pedido, en una sola consulta; los ids inexistentes no aparecen. */
	Map<UUID, String> findNamesByIds(Collection<UUID> ids);
}
