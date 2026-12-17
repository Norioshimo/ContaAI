package xyz.orioportfolio.contaai.modules.chat.application.query;

import java.util.UUID;

import xyz.orioportfolio.contaai.shared.util.PageQuery;

public record ListConversationsQuery(UUID companyId, UUID userId, PageQuery page) {
}
