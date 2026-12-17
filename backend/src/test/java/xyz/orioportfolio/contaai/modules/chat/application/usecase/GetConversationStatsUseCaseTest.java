package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationStats;
import xyz.orioportfolio.contaai.modules.chat.domain.port.ConversationRepository;

class GetConversationStatsUseCaseTest {

	private final ConversationRepository repository = mock(ConversationRepository.class);
	private final GetConversationStatsUseCase useCase = new GetConversationStatsUseCase(repository);

	@Test
	void devuelveLasDeLaEmpresaYLasPropias() {
		UUID company = UUID.randomUUID();
		UUID user = UUID.randomUUID();
		when(repository.countByCompany(company)).thenReturn(7L);
		when(repository.countByOwner(user, company)).thenReturn(2L);

		assertThat(useCase.execute(company, user)).isEqualTo(new ConversationStats(7, 2));
	}
}
