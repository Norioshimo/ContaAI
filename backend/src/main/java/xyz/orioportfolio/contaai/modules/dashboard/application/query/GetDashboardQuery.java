package xyz.orioportfolio.contaai.modules.dashboard.application.query;

import java.util.UUID;

public record GetDashboardQuery(UUID companyId, UUID userId) {
}
