package aula.microservicos.login.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "NovoUsuarioRequest", description = "Dados do usuario a ser cadastrado")
public record NovoUsuarioRequest(
        @Schema(description = "Nome do usuario (maximo 100 caracteres)", example = "carlos", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank @Size(max = 100) String username,
        @Schema(description = "Senha (maximo 10 caracteres)", example = "carlos123", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank @Size(max = 10) String senha) {
}
