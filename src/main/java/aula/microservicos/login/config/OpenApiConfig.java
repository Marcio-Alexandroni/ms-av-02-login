package aula.microservicos.login.config;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

@Configuration
@OpenAPIDefinition(info = @Info(title = "Login Service", version = "1.0.0",
        description = "Login, troca de senha, cadastro, listagem e desbloqueio de usuarios"))
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic",
        description = "Usuarios com roles (tabelas users/authorities): admin/admin123 (ROLE_ADMIN), manut/manut123 (ROLE_MANUTENCAO)")
public class OpenApiConfig {
}
