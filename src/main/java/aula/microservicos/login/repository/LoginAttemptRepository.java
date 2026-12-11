package aula.microservicos.login.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Acesso a tabela "login_attempts" do enunciado (controle de falhas e bloqueio). */
@Repository
public class LoginAttemptRepository {

    private final JdbcTemplate jdbc;

    public LoginAttemptRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean estaBloqueado(String username) {
        Integer total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM login_attempts WHERE username = ? AND locked = TRUE", Integer.class, username);
        return total != null && total > 0;
    }

    /**
     * Registra uma falha de forma atomica e bloqueia o usuario ao atingir o limite.
     *
     * @return true se o usuario ficou (ou ja estava) bloqueado
     */
    public boolean registrarFalha(String username, int falhasParaBloqueio) {
        Timestamp agora = Timestamp.valueOf(LocalDateTime.now());
        jdbc.update("""
                INSERT INTO login_attempts (username, failed_attempts, locked, updated_at)
                SELECT ?, 0, FALSE, ? WHERE NOT EXISTS (SELECT 1 FROM login_attempts WHERE username = ?)
                """, username, agora, username);
        // No UPDATE, as colunas do lado direito referem-se aos valores ANTERIORES da linha
        jdbc.update("""
                UPDATE login_attempts
                   SET failed_attempts = failed_attempts + 1,
                       last_failed_at = ?,
                       locked_at = CASE WHEN locked = FALSE AND failed_attempts + 1 >= ? THEN ? ELSE locked_at END,
                       locked = CASE WHEN failed_attempts + 1 >= ? THEN TRUE ELSE locked END,
                       updated_at = ?
                 WHERE username = ?
                """, agora, falhasParaBloqueio, agora, falhasParaBloqueio, agora, username);
        return estaBloqueado(username);
    }

    /** Zera as falhas apos um login com sucesso. */
    public void zerarFalhas(String username) {
        jdbc.update("""
                UPDATE login_attempts SET failed_attempts = 0, updated_at = ?
                 WHERE username = ? AND failed_attempts > 0
                """, Timestamp.valueOf(LocalDateTime.now()), username);
    }

    /** Desbloqueia o usuario e zera as falhas. */
    public void desbloquear(String username) {
        jdbc.update("""
                UPDATE login_attempts SET locked = FALSE, failed_attempts = 0, locked_at = NULL, updated_at = ?
                 WHERE username = ?
                """, Timestamp.valueOf(LocalDateTime.now()), username);
    }

    public long contarBloqueados() {
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM login_attempts WHERE locked = TRUE", Long.class);
        return total == null ? 0 : total;
    }
}
