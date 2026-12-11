# MS-AV-02 - Segurança e Observabilidade

Serviço de login RESTful em **Spring Boot 4.1.1 / Java 17**:

- usuários com *roles* via `JdbcUserDetailsManager`
- bloqueio por tentativas de login
- métricas no Prometheus
- dashboard no Grafana
- documentação OpenAPI/Swagger

![Dashboard Grafana](docs/dashboard-grafana.png)

## End-points

| Método | Rota | Acesso | Corpo | Respostas |
|---|---|---|---|---|
| POST | `/login` | público | `{"username":"","senha":""}` | 200 válido · 401 inválido ou bloqueado · 400 JSON inválido |
| PUT | `/trocarsenha/{userid}` | público | `{"atual":"","nova":""}` | 200 · 401 senha atual errada · 403 bloqueado · 404 usuário inexistente · 400 |
| POST | `/` | `ROLE_MANUTENCAO` | `{"username":"","senha":""}` | 201 · 409 já existe · 400 · 401 · 403 |
| GET | `/` | `ROLE_MANUTENCAO` | — | 200 (lista JSON) · 401 · 403 |
| PUT | `/unlock/{userid}` | `ROLE_ADMIN` | — | 200 · 404 · 401 · 403 |

Os end-points protegidos usam **HTTP Basic**, com os usuários das tabelas `users`/`authorities` (`JdbcUserDetailsManager`):

| Usuário | Senha | Role |
|---|---|---|
| `admin` | `admin123` | `ROLE_ADMIN` |
| `manut` | `manut123` | `ROLE_MANUTENCAO` |

Usuários do sistema (tabela `usuarios`, usados no `/login`): `joao`/`joao123` e `maria`/`maria123`.

## Regras implementadas

- **Login** (`POST /login`): confere usuário e senha na tabela `usuarios`.
- **Bloqueio:** ao falhar **2 vezes seguidas** ("mais de uma vez"), o usuário fica bloqueado na tabela `login_attempts` (`locked = TRUE`, `locked_at`). O limite fica em `login.falhas-para-bloqueio`. Um login com sucesso zera as falhas.
- **Usuário bloqueado** recebe 401 (`"Usuario bloqueado"`), mesmo com a senha correta.
- **Usuário inexistente** recebe 401, mas não gera registro em `login_attempts`.
- **Troca de senha** (`PUT /trocarsenha`):
  - a senha atual errada conta como falha de login, porque o end-point é público e isso evita força bruta;
  - usuário bloqueado não troca a senha;
  - a nova senha tem no máximo 10 caracteres (`usuarios.senha` é `VARCHAR(10)`).
- **`PUT /unlock/{userid}`**: zera `failed_attempts`, marca `locked = FALSE` e limpa `locked_at`.
- **`GET /`**: retorna `username`, `bloqueado` e `tentativasFalhas`. **A senha nunca é retornada.**

## Executar

```bash
./mvnw spring-boot:run
```

- Swagger: http://localhost:8080/swagger-ui/index.html (botão **Authorize** para os end-points protegidos)
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Métricas: http://localhost:8080/actuator/prometheus
- Console H2: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:logindb`, usuário `sa`, senha `password`)

### Testes

```bash
./mvnw test
```

São 11 testes de integração via HTTP, cobrindo:

- login válido e inválido
- bloqueio, desbloqueio e permissões por role
- troca de senha
- métricas
- Swagger

### Exemplos com curl

```bash
curl -i -X POST localhost:8080/login -H 'Content-Type: application/json' -d '{"username":"joao","senha":"joao123"}'
curl -i -X PUT localhost:8080/trocarsenha/joao -H 'Content-Type: application/json' -d '{"atual":"joao123","nova":"nova123"}'
curl -i -u manut:manut123 -X POST localhost:8080/ -H 'Content-Type: application/json' -d '{"username":"carlos","senha":"carlos1"}'
curl -i -u manut:manut123 localhost:8080/
curl -i -u admin:admin123 -X PUT localhost:8080/unlock/maria
```

## Indicadores (Micrometer → Prometheus)

| Métrica Prometheus | Tipo | Significado |
|---|---|---|
| `login_validos_total` | counter | quantidade de logins válidos |
| `login_invalidos_total` | counter | quantidade de logins inválidos (inclui tentativas de usuário bloqueado) |
| `usuarios_bloqueados` | gauge | total de usuários com `locked = TRUE` em `login_attempts` |

Os contadores ficam em memória e zeram quando a aplicação reinicia. O gauge de bloqueados é lido do banco a cada coleta.

## Prometheus + Grafana

Com a aplicação rodando na porta 8080:

```bash
cd observabilidade
docker compose up -d
```

- Prometheus: http://localhost:9090, coletando `host.docker.internal:8080/actuator/prometheus` (arquivo `prometheus/prometheus.yml`).
- Grafana: http://localhost:3000 (`admin`/`admin`). O datasource e o dashboard **"Login Service - Segurança e Observabilidade"** já são provisionados automaticamente.

Sem Docker, use `prometheus/prometheus-local.yml` (alvo `localhost:8080`). No Grafana, crie o datasource Prometheus em `http://localhost:9090` e importe o dashboard.

### Arquivos do dashboard

| Arquivo | Conteúdo |
|---|---|
| `observabilidade/grafana/dashboards/login-service.json` | dashboard provisionado |
| `observabilidade/grafana/export/dashboard-export-classic.json` | export do Grafana 13.4 ("Export as code" → Classic, "Export for sharing externally") |
| `observabilidade/grafana/export/dashboard-export-v2.json` | export do Grafana 13.4 ("Export as code" → V2 Resource, "Share dashboard with another instance") |
| `docs/dashboard-grafana.png` | print do dashboard |

Painéis:

- Logins válidos
- Logins inválidos
- Usuários bloqueados
- Evolução dos três indicadores no tempo

## Estrutura

```
src/main/java/aula/microservicos/login
├── config/        SecurityConfig (roles + JdbcUserDetailsManager), OpenApiConfig
├── controller/    UsuarioController (end-points), ApiExceptionHandler
├── dto/           records de requisição/resposta (com @Schema)
├── metrics/       LoginMetrics (counters + gauge)
├── repository/    UsuarioRepository, LoginAttemptRepository (JdbcTemplate)
└── service/       LoginService (regras de login, bloqueio, troca de senha)
src/main/resources
├── schema.sql     tabelas login_attempts, usuarios (enunciado) + users/authorities
└── data.sql       usuários iniciais
```
