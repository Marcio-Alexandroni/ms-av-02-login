package aula.microservicos.login.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import aula.microservicos.login.dto.LoginRequest;
import aula.microservicos.login.dto.MensagemResponse;
import aula.microservicos.login.dto.NovoUsuarioRequest;
import aula.microservicos.login.dto.TrocaSenhaRequest;
import aula.microservicos.login.dto.UsuarioResponse;
import aula.microservicos.login.service.LoginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
public class UsuarioController {

    private final LoginService service;

    public UsuarioController(LoginService service) {
        this.service = service;
    }

    @Operation(summary = "Efetua login", tags = { "login" },
            description = "Publico. Valida usuario e senha na tabela usuarios. Ao falhar 2 vezes seguidas o usuario e bloqueado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario e senha validos",
                    content = @Content(schema = @Schema(implementation = MensagemResponse.class))),
            @ApiResponse(responseCode = "400", description = "Corpo da requisicao invalido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario e senha invalidos ou usuario bloqueado",
                    content = @Content(schema = @Schema(implementation = MensagemResponse.class))) })
    @PostMapping("/login")
    public ResponseEntity<MensagemResponse> login(@Valid @RequestBody LoginRequest req) {
        return switch (service.login(req.username(), req.senha())) {
            case SUCESSO -> ResponseEntity.ok(new MensagemResponse("Login efetuado com sucesso"));
            case BLOQUEADO -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MensagemResponse("Usuario bloqueado"));
            case CREDENCIAIS_INVALIDAS -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MensagemResponse("Usuario ou senha invalidos"));
        };
    }

    @Operation(summary = "Troca a senha", tags = { "login" },
            description = "Publico. Confere a senha atual na base de dados e grava a nova senha (maximo 10 caracteres).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Senha alterada",
                    content = @Content(schema = @Schema(implementation = MensagemResponse.class))),
            @ApiResponse(responseCode = "400", description = "Corpo da requisicao invalido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Senha atual incorreta (conta como falha de login)",
                    content = @Content(schema = @Schema(implementation = MensagemResponse.class))),
            @ApiResponse(responseCode = "403", description = "Usuario bloqueado",
                    content = @Content(schema = @Schema(implementation = MensagemResponse.class))),
            @ApiResponse(responseCode = "404", description = "Usuario nao encontrado",
                    content = @Content(schema = @Schema(implementation = MensagemResponse.class))) })
    @PutMapping("/trocarsenha/{userid}")
    public ResponseEntity<MensagemResponse> trocarSenha(
            @Parameter(description = "Usuario que tera a senha trocada", example = "joao") @PathVariable String userid,
            @Valid @RequestBody TrocaSenhaRequest req) {
        return switch (service.trocarSenha(userid, req.atual(), req.nova())) {
            case SUCESSO -> ResponseEntity.ok(new MensagemResponse("Senha alterada com sucesso"));
            case NAO_ENCONTRADO -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new MensagemResponse("Usuario nao encontrado"));
            case SENHA_INCORRETA -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MensagemResponse("Senha atual incorreta"));
            case BLOQUEADO -> ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MensagemResponse("Usuario bloqueado"));
        };
    }

    @Operation(summary = "Cadastra um usuario", tags = { "usuarios" }, description = "Requer ROLE_MANUTENCAO.",
            security = @SecurityRequirement(name = "basicAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario cadastrado",
                    content = @Content(schema = @Schema(implementation = MensagemResponse.class))),
            @ApiResponse(responseCode = "400", description = "Corpo da requisicao invalido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Nao autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sem a role ROLE_MANUTENCAO", content = @Content),
            @ApiResponse(responseCode = "409", description = "Usuario ja existe",
                    content = @Content(schema = @Schema(implementation = MensagemResponse.class))) })
    @PostMapping("/")
    public ResponseEntity<MensagemResponse> cadastrar(@Valid @RequestBody NovoUsuarioRequest req) {
        if (!service.cadastrar(req.username(), req.senha())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(new MensagemResponse("Usuario ja existe"));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(new MensagemResponse("Usuario cadastrado"));
    }

    @Operation(summary = "Lista os usuarios", tags = { "usuarios" }, description = "Requer ROLE_MANUTENCAO.",
            security = @SecurityRequirement(name = "basicAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de usuarios",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = UsuarioResponse.class)))),
            @ApiResponse(responseCode = "401", description = "Nao autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sem a role ROLE_MANUTENCAO", content = @Content) })
    @GetMapping("/")
    public List<UsuarioResponse> listar() {
        return service.listar();
    }

    @Operation(summary = "Desbloqueia um usuario", tags = { "usuarios" }, description = "Requer ROLE_ADMIN.",
            security = @SecurityRequirement(name = "basicAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario desbloqueado",
                    content = @Content(schema = @Schema(implementation = MensagemResponse.class))),
            @ApiResponse(responseCode = "401", description = "Nao autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sem a role ROLE_ADMIN", content = @Content),
            @ApiResponse(responseCode = "404", description = "Usuario nao encontrado",
                    content = @Content(schema = @Schema(implementation = MensagemResponse.class))) })
    @PutMapping("/unlock/{userid}")
    public ResponseEntity<MensagemResponse> desbloquear(
            @Parameter(description = "Usuario a ser desbloqueado", example = "joao") @PathVariable String userid) {
        if (!service.desbloquear(userid)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new MensagemResponse("Usuario nao encontrado"));
        }
        return ResponseEntity.ok(new MensagemResponse("Usuario desbloqueado"));
    }
}
