package aula.microservicos.login.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import aula.microservicos.login.dto.UsuarioResponse;

/** Acesso a tabela "usuarios" do enunciado. */
@Repository
public class UsuarioRepository {

    private final JdbcTemplate jdbc;

    public UsuarioRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<String> buscarSenha(String username) {
        return jdbc.query("SELECT senha FROM usuarios WHERE username = ?",
                (rs, i) -> rs.getString("senha"), username).stream().findFirst();
    }

    public boolean existe(String username) {
        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM usuarios WHERE username = ?", Integer.class, username);
        return total != null && total > 0;
    }

    public void inserir(String username, String senha) {
        jdbc.update("INSERT INTO usuarios (username, senha) VALUES (?, ?)", username, senha);
    }

    public void atualizarSenha(String username, String senha) {
        jdbc.update("UPDATE usuarios SET senha = ? WHERE username = ?", senha, username);
    }

    /** Lista os usuarios com a situacao de bloqueio (LEFT JOIN com login_attempts). */
    public List<UsuarioResponse> listar() {
        return jdbc.query("""
                SELECT u.username,
                       COALESCE(a.locked, FALSE) AS locked,
                       COALESCE(a.failed_attempts, 0) AS failed_attempts
                  FROM usuarios u
                  LEFT JOIN login_attempts a ON a.username = u.username
                 ORDER BY u.username
                """,
                (rs, i) -> new UsuarioResponse(rs.getString("username"), rs.getBoolean("locked"),
                        rs.getInt("failed_attempts")));
    }
}
