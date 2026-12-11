package aula.microservicos.login.metrics;

import org.springframework.stereotype.Component;

import aula.microservicos.login.repository.LoginAttemptRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Indicadores expostos em /actuator/prometheus:
 * - login_validos_total   (counter)
 * - login_invalidos_total (counter)
 * - usuarios_bloqueados   (gauge, lido da tabela login_attempts a cada coleta)
 */
@Component
public class LoginMetrics {

    private final Counter loginsValidos;
    private final Counter loginsInvalidos;

    public LoginMetrics(MeterRegistry registry, LoginAttemptRepository attempts) {
        loginsValidos = Counter.builder("login.validos")
                .description("Quantidade de logins validos")
                .register(registry);
        loginsInvalidos = Counter.builder("login.invalidos")
                .description("Quantidade de logins invalidos")
                .register(registry);
        Gauge.builder("usuarios.bloqueados", attempts, LoginAttemptRepository::contarBloqueados)
                .description("Total de usuarios bloqueados")
                .register(registry);
    }

    public void loginValido() {
        loginsValidos.increment();
    }

    public void loginInvalido() {
        loginsInvalidos.increment();
    }
}
