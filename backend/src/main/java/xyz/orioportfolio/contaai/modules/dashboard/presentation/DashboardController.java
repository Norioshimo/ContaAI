package xyz.orioportfolio.contaai.modules.dashboard.presentation;

import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import xyz.orioportfolio.contaai.modules.dashboard.application.query.GetDashboardQuery;
import xyz.orioportfolio.contaai.modules.dashboard.application.usecase.GetDashboardUseCase;
import xyz.orioportfolio.contaai.modules.dashboard.presentation.dto.DashboardResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.RoleExpressions;
import xyz.orioportfolio.contaai.shared.security.TenantContext;

/** Métricas del inicio. El companyId y el userId salen siempre del JWT. */
@RestController
@RequestMapping("/api/v1/stats")
@Tag(name = "Dashboard", description = "Resumen de documentos y conversaciones de la empresa")
public class DashboardController {

	private final GetDashboardUseCase getDashboard;
	private final TenantContext tenantContext;
	private final CurrentUserProvider currentUserProvider;

	public DashboardController(GetDashboardUseCase getDashboard, TenantContext tenantContext,
			CurrentUserProvider currentUserProvider) {
		this.getDashboard = getDashboard;
		this.tenantContext = tenantContext;
		this.currentUserProvider = currentUserProvider;
	}

	@GetMapping
	@PreAuthorize(RoleExpressions.COMPANY_MEMBER)
	@Operation(summary = "Ver las métricas y la actividad reciente de la empresa")
	public DashboardResponse get() {
		UUID companyId = tenantContext.requireCompanyId();
		UUID userId = currentUserProvider.get().userId();
		return DashboardResponse.from(getDashboard.execute(new GetDashboardQuery(companyId, userId)));
	}
}
