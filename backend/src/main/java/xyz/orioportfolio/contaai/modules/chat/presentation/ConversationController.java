package xyz.orioportfolio.contaai.modules.chat.presentation;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import xyz.orioportfolio.contaai.modules.chat.application.command.DeleteConversationCommand;
import xyz.orioportfolio.contaai.modules.chat.application.command.RenameConversationCommand;
import xyz.orioportfolio.contaai.modules.chat.application.command.SendMessageCommand;
import xyz.orioportfolio.contaai.modules.chat.application.command.StartConversationCommand;
import xyz.orioportfolio.contaai.modules.chat.application.query.GetConversationQuery;
import xyz.orioportfolio.contaai.modules.chat.application.query.ListConversationsQuery;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.DeleteConversationUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.GetConversationUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.ListConversationsUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.RenameConversationUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.SendMessageUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.StartConversationUseCase;
import xyz.orioportfolio.contaai.modules.chat.presentation.dto.ConversationDetailResponse;
import xyz.orioportfolio.contaai.modules.chat.presentation.dto.ConversationResponse;
import xyz.orioportfolio.contaai.modules.chat.presentation.dto.ConversationSummaryResponse;
import xyz.orioportfolio.contaai.modules.chat.presentation.dto.MessageResponse;
import xyz.orioportfolio.contaai.modules.chat.presentation.dto.RenameConversationRequest;
import xyz.orioportfolio.contaai.modules.chat.presentation.dto.SendMessageRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import xyz.orioportfolio.contaai.shared.response.PageResponse;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.RoleExpressions;
import xyz.orioportfolio.contaai.shared.security.TenantContext;
import xyz.orioportfolio.contaai.shared.util.PageQuery;

/** Conversaciones del usuario autenticado. El companyId y el userId salen siempre del JWT. */
@RestController
@RequestMapping("/api/v1/conversations")
@Tag(name = "Conversaciones", description = "Historial de preguntas y respuestas de cada usuario")
public class ConversationController {

	private final StartConversationUseCase startConversation;
	private final ListConversationsUseCase listConversations;
	private final GetConversationUseCase getConversation;
	private final RenameConversationUseCase renameConversation;
	private final DeleteConversationUseCase deleteConversation;
	private final SendMessageUseCase sendMessage;
	private final TenantContext tenantContext;
	private final CurrentUserProvider currentUserProvider;

	public ConversationController(StartConversationUseCase startConversation,
			ListConversationsUseCase listConversations, GetConversationUseCase getConversation,
			RenameConversationUseCase renameConversation, DeleteConversationUseCase deleteConversation,
			SendMessageUseCase sendMessage, TenantContext tenantContext, CurrentUserProvider currentUserProvider) {
		this.startConversation = startConversation;
		this.listConversations = listConversations;
		this.getConversation = getConversation;
		this.renameConversation = renameConversation;
		this.deleteConversation = deleteConversation;
		this.sendMessage = sendMessage;
		this.tenantContext = tenantContext;
		this.currentUserProvider = currentUserProvider;
	}

	@PostMapping
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Crear una conversación vacía")
	public ResponseEntity<ConversationResponse> start() {
		UUID companyId = tenantContext.requireCompanyId();
		ConversationResponse response = ConversationResponse
				.from(startConversation.execute(new StartConversationCommand(companyId, userId())));
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@GetMapping
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Listar las conversaciones propias, de la más reciente a la más antigua")
	public PageResponse<ConversationSummaryResponse> list(@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size) {
		UUID companyId = tenantContext.requireCompanyId();
		return PageResponse.from(
				listConversations.execute(new ListConversationsQuery(companyId, userId(), PageQuery.of(page, size))),
				ConversationSummaryResponse::from);
	}

	@GetMapping("/{id}")
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Ver una conversación propia con sus mensajes y fuentes")
	public ConversationDetailResponse get(@PathVariable UUID id) {
		UUID companyId = tenantContext.requireCompanyId();
		return ConversationDetailResponse
				.from(getConversation.execute(new GetConversationQuery(companyId, userId(), id)));
	}

	@PatchMapping("/{id}")
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Renombrar una conversación propia")
	public ConversationResponse rename(@PathVariable UUID id,
			@Valid @RequestBody RenameConversationRequest request) {
		UUID companyId = tenantContext.requireCompanyId();
		return ConversationResponse.from(renameConversation
				.execute(new RenameConversationCommand(companyId, userId(), id, request.title())));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Eliminar una conversación propia con sus mensajes")
	public ResponseEntity<Void> delete(@PathVariable UUID id) {
		UUID companyId = tenantContext.requireCompanyId();
		deleteConversation.execute(new DeleteConversationCommand(companyId, userId(), id));
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{id}/messages")
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Preguntar dentro de una conversación; guarda la pregunta y la respuesta con sus fuentes")
	public ResponseEntity<MessageResponse> send(@PathVariable UUID id,
			@Valid @RequestBody SendMessageRequest request) {
		UUID companyId = tenantContext.requireCompanyId();
		MessageResponse response = MessageResponse.from(
				sendMessage.execute(new SendMessageCommand(companyId, userId(), id, request.question(),
				request.answerModel())));
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	private UUID userId() {
		return currentUserProvider.get().userId();
	}
}
