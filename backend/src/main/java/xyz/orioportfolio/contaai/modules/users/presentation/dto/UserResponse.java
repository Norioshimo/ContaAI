package xyz.orioportfolio.contaai.modules.users.presentation.dto;

import java.time.Instant;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;

public record UserResponse(UUID id, String name, String email, String role, String status,
		boolean mustChangePassword, Instant createdAt) {

	public static UserResponse from(UserResult result) {
		return new UserResponse(result.id(), result.name(), result.email(), result.role(), result.status(),
				result.mustChangePassword(), result.createdAt());
	}
}
