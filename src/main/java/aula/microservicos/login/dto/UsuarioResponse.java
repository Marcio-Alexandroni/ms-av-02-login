package aula.microservicos.login.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "Usuario", description = "Usuario cadastrado (a senha nunca e retornada)")
public record UsuarioResponse(
        @Schema(description = "Nome do usuario", example = "joao") String username,
        @Schema(description = "Indica se o usuario esta bloqueado", example = "false") boolean bloqueado,
        @Schema(description = "Quantidade de falhas de login consecutivas", example = "0") int tentativasFalhas) {
}
