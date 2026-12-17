package xyz.orioportfolio.contaai.modules.chat.infrastructure.persistence;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;
import xyz.orioportfolio.contaai.modules.chat.domain.port.ConversationRepository;
import jakarta.persistence.EntityManager;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@Repository
public class ConversationRepositoryAdapter implements ConversationRepository {

	private static final Sort LATEST_FIRST = Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.desc("id"));

	private final SpringDataConversationRepository springDataRepository;
	private final EntityManager entityManager;

	ConversationRepositoryAdapter(SpringDataConversationRepository springDataRepository, EntityManager entityManager) {
		this.springDataRepository = springDataRepository;
		this.entityManager = entityManager;
	}

	@Override
	@Transactional
	public void save(Conversation conversation) {
		ConversationJpaEntity entity = springDataRepository.findById(conversation.id()).orElse(null);
		boolean isNew = entity == null;
		if (isNew) {
			entity = new ConversationJpaEntity();
			entity.setId(conversation.id());
			entity.setCompanyId(conversation.companyId());
			entity.setUserId(conversation.userId());
			entity.setCreatedAt(conversation.createdAt());
		}
		entity.setTitle(conversation.title());
		entity.setUpdatedAt(conversation.updatedAt());

		Set<UUID> stored = entity.getMessages().stream().map(MessageJpaEntity::getId).collect(Collectors.toSet());
		ConversationJpaEntity target = entity;
		conversation.messages().stream()
				.filter(message -> !stored.contains(message.id()))
				.forEach(message -> target.getMessages().add(ConversationMapper.toJpa(message, target)));

		if (isNew) {
			entityManager.persist(entity);
		}
		entityManager.flush();
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Conversation> findByIdAndOwner(UUID id, UUID userId, UUID companyId) {
		return springDataRepository.findByIdAndUserIdAndCompanyId(id, userId, companyId)
				.map(ConversationMapper::toDomain);
	}

	@Override
	public PageResult<Conversation> findAllByOwner(UUID userId, UUID companyId, PageQuery query) {
		Page<ConversationJpaEntity> page = springDataRepository.findByUserIdAndCompanyId(userId, companyId,
				PageRequest.of(query.page(), query.size(), LATEST_FIRST));
		return PageResult.of(page.getContent().stream().map(ConversationMapper::toSummary).toList(), query,
				page.getTotalElements());
	}

	@Override
	public long countByCompany(UUID companyId) {
		return springDataRepository.countByCompanyId(companyId);
	}

	@Override
	public long countByOwner(UUID userId, UUID companyId) {
		return springDataRepository.countByUserIdAndCompanyId(userId, companyId);
	}

	@Override
	@Transactional
	public void delete(Conversation conversation) {
		springDataRepository.deleteOwned(conversation.id(), conversation.userId(), conversation.companyId());
	}
}
