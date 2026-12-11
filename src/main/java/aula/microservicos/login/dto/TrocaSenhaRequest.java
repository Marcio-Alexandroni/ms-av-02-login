package aula.microservicos.login.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "TrocaSenhaRequest", description = "Senha atual e nova senha")
public record TrocaSenhaRequest(
        @Schema(description = "Senha atual", example = "joao123", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank String atual,
        @Schema(description = "Nova senha (maximo 10 caracteres - coluna usuarios.senha e VARCHAR(10))", example = "nova123",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank @Size(max = 10) String nova) {
}
