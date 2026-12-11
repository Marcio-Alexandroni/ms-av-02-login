package aula.microservicos.login.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import aula.microservicos.login.dto.UsuarioResponse;
import aula.microservicos.login.metrics.LoginMetrics;
import aula.microservicos.login.repository.LoginAttemptRepository;
import aula.microservicos.login.repository.UsuarioRepository;

@Service
public class LoginService {

    public enum ResultadoLogin { SUCESSO, CREDENCIAIS_INVALIDAS, BLOQUEADO }

    public enum ResultadoTroca { SUCESSO, NAO_ENCONTRADO, SENHA_INCORRETA, BLOQUEADO }

    private final UsuarioRepository usuarios;
    private final LoginAttemptRepository attempts;
    private final LoginMetrics metrics;
    private final int falhasParaBloqueio;

    public LoginService(UsuarioRepository usuarios, LoginAttemptRepository attempts, LoginMetrics metrics,
            @Value("${login.falhas-para-bloqueio:2}") int falhasParaBloqueio) {
        this.usuarios = usuarios;
        this.attempts = attempts;
        this.metrics = metrics;
        this.falhasParaBloqueio = falhasParaBloqueio;
    }

    @Transactional
    public ResultadoLogin login(String username, String senha) {
        Optional<String> senhaCadastrada = usuarios.buscarSenha(username);

        if (senhaCadastrada.isPresent() && attempts.estaBloqueado(username)) {
            metrics.loginInvalido();
            return ResultadoLogin.BLOQUEADO;
        }

        if (senhaCadastrada.isPresent() && iguais(senhaCadastrada.get(), senha)) {
            attempts.zerarFalhas(username);
            metrics.loginValido();
            return ResultadoLogin.SUCESSO;
        }

        metrics.loginInvalido();
        // so controla falhas de usuarios existentes (bloquear usuario inexistente nao tem efeito)
        if (senhaCadastrada.isPresent() && attempts.registrarFalha(username, falhasParaBloqueio)) {
            return ResultadoLogin.BLOQUEADO;
        }
        return ResultadoLogin.CREDENCIAIS_INVALIDAS;
    }

    @Transactional
    public ResultadoTroca trocarSenha(String username, String atual, String nova) {
        Optional<String> senhaCadastrada = usuarios.buscarSenha(username);
        if (senhaCadastrada.isEmpty()) {
            return ResultadoTroca.NAO_ENCONTRADO;
        }
        if (attempts.estaBloqueado(username)) {
            return ResultadoTroca.BLOQUEADO;
        }
        if (!iguais(senhaCadastrada.get(), atual)) {
            // o end-point e publico: senha atual errada conta como falha para evitar forca bruta
            attempts.registrarFalha(username, falhasParaBloqueio);
            return ResultadoTroca.SENHA_INCORRETA;
        }
        usuarios.atualizarSenha(username, nova);
        attempts.zerarFalhas(username);
        return ResultadoTroca.SUCESSO;
    }

    /** @return false se o usuario ja existe */
    @Transactional
    public boolean cadastrar(String username, String senha) {
        if (usuarios.existe(username)) {
            return false;
        }
        usuarios.inserir(username, senha);
        return true;
    }

    public List<UsuarioResponse> listar() {
        return usuarios.listar();
    }

    /** @return false se o usuario nao existe */
    @Transactional
    public boolean desbloquear(String username) {
        if (!usuarios.existe(username)) {
            return false;
        }
        attempts.desbloquear(username);
        return true;
    }

    /** Comparacao em tempo constante (evita ataque de temporizacao). */
    private static boolean iguais(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
