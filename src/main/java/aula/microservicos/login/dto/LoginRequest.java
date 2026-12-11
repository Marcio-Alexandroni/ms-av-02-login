package aula.microservicos.login.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "LoginRequest", description = "Credenciais para login")
public record LoginRequest(
        @Schema(description = "Nome do usuario", example = "joao", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank String username,
        @Schema(description = "Senha do usuario", example = "joao123", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank String senha) {
}
