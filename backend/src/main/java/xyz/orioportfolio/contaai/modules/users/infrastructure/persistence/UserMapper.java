package xyz.orioportfolio.contaai.modules.users.infrastructure.persistence;

import xyz.orioportfolio.contaai.modules.users.domain.model.User;

final class UserMapper {

	private UserMapper() {
	}

	static User toDomain(UserJpaEntity entity) {
		return User.restore(entity.getId(), entity.getCompanyId(), entity.getName(), entity.getEmail(),
				entity.getPasswordHash(), entity.getRole(), entity.getStatus(), entity.isMustChangePassword(),
				entity.getCreatedAt(), entity.getUpdatedAt());
	}

	static UserJpaEntity toJpa(User user) {
		UserJpaEntity entity = new UserJpaEntity();
		entity.setId(user.id());
		entity.setCompanyId(user.companyId());
		entity.setName(user.name());
		entity.setEmail(user.email());
		entity.setPasswordHash(user.passwordHash());
		entity.setRole(user.role());
		entity.setStatus(user.status());
		entity.setMustChangePassword(user.mustChangePassword());
		entity.setCreatedAt(user.createdAt());
		entity.setUpdatedAt(user.updatedAt());
		return entity;
	}
}
