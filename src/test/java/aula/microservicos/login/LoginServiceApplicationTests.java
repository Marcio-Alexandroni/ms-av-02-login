package aula.microservicos.login;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/** Testes de ponta a ponta via HTTP (aplicacao real em porta aleatoria). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LoginServiceApplicationTests {

    private static final String ADMIN = "admin:admin123";
    private static final String MANUT = "manut:manut123";

    @Value("${local.server.port}")
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    // ---------- utilitarios ----------

    private HttpResponse<String> call(String method, String path, String json, String basic) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, json == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json));
        if (json != null) {
            b.header("Content-Type", "application/json");
        }
        if (basic != null) {
            b.header("Authorization",
                    "Basic " + Base64.getEncoder().encodeToString(basic.getBytes(StandardCharsets.UTF_8)));
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> login(String user, String senha) throws Exception {
        return call("POST", "/login", "{\"username\":\"" + user + "\",\"senha\":\"" + senha + "\"}", null);
    }

    /** Cria um usuario novo (nome unico) para isolar cada teste. */
    private String novoUsuario(String senha) throws Exception {
        String user = "u" + UUID.randomUUID().toString().substring(0, 8);
        HttpResponse<String> r = call("POST", "/", "{\"username\":\"" + user + "\",\"senha\":\"" + senha + "\"}", MANUT);
        assertEquals(201, r.statusCode(), r.body());
        return user;
    }

    private double metrica(String nome) throws Exception {
        String body = call("GET", "/actuator/prometheus", null, null).body();
        Matcher m = Pattern.compile("(?m)^" + nome + "\\{[^}]*\\} ([0-9.Ee+-]+)$").matcher(body);
        assertTrue(m.find(), "metrica nao encontrada: " + nome);
        return Double.parseDouble(m.group(1));
    }

    // ---------- login e bloqueio ----------

    @Test
    void loginValidoRetorna200() throws Exception {
        String u = novoUsuario("abc123");
        assertEquals(200, login(u, "abc123").statusCode());
    }

    @Test
    void loginInvalidoRetorna401EUsuarioInexistenteTambem() throws Exception {
        String u = novoUsuario("abc123");
        HttpResponse<String> r = login(u, "errada");
        assertEquals(401, r.statusCode());
        assertTrue(r.body().contains("Usuario ou senha invalidos"));
        assertEquals(401, login("naoexiste", "x").statusCode());
    }

    @Test
    void bloqueiaNaSegundaFalhaEDesbloqueiaComAdmin() throws Exception {
        String u = novoUsuario("abc123");
        assertTrue(login(u, "e1").body().contains("Usuario ou senha invalidos"));
        HttpResponse<String> r = login(u, "e2");
        assertEquals(401, r.statusCode());
        assertTrue(r.body().contains("Usuario bloqueado"));

        // bloqueado: mesmo com a senha correta retorna 401
        r = login(u, "abc123");
        assertEquals(401, r.statusCode());
        assertTrue(r.body().contains("Usuario bloqueado"));

        assertEquals(403, call("PUT", "/unlock/" + u, null, MANUT).statusCode());
        assertEquals(200, call("PUT", "/unlock/" + u, null, ADMIN).statusCode());
        assertEquals(200, login(u, "abc123").statusCode());
    }

    @Test
    void loginComSucessoZeraAsFalhas() throws Exception {
        String u = novoUsuario("abc123");
        assertEquals(401, login(u, "e1").statusCode());
        assertEquals(200, login(u, "abc123").statusCode());
        HttpResponse<String> r = login(u, "e2");
        assertTrue(r.body().contains("Usuario ou senha invalidos"), "nao deveria bloquear: " + r.body());
        assertEquals(200, login(u, "abc123").statusCode());
    }

    @Test
    void jsonInvalidoRetorna400() throws Exception {
        assertEquals(400, call("POST", "/login", "{\"username\":\"\"}", null).statusCode());
        assertEquals(400, call("POST", "/login", "xx", null).statusCode());
    }

    // ---------- troca de senha ----------

    @Test
    void trocaSenha() throws Exception {
        String u = novoUsuario("velha1");
        assertEquals(400, call("PUT", "/trocarsenha/" + u, "{\"atual\":\"velha1\",\"nova\":\"12345678901\"}", null)
                .statusCode());
        assertEquals(404, call("PUT", "/trocarsenha/naoexiste", "{\"atual\":\"a\",\"nova\":\"b\"}", null).statusCode());
        assertEquals(200, call("PUT", "/trocarsenha/" + u, "{\"atual\":\"velha1\",\"nova\":\"nova1\"}", null)
                .statusCode());
        assertEquals(401, login(u, "velha1").statusCode());
        assertEquals(200, login(u, "nova1").statusCode());
    }

    @Test
    void trocaSenhaComSenhaAtualErradaContaComoFalhaEBloqueia() throws Exception {
        String u = novoUsuario("abc123");
        assertEquals(401, call("PUT", "/trocarsenha/" + u, "{\"atual\":\"x\",\"nova\":\"y\"}", null).statusCode());
        assertEquals(401, call("PUT", "/trocarsenha/" + u, "{\"atual\":\"x\",\"nova\":\"y\"}", null).statusCode());
        assertEquals(403, call("PUT", "/trocarsenha/" + u, "{\"atual\":\"abc123\",\"nova\":\"y\"}", null)
                .statusCode());
        assertTrue(login(u, "abc123").body().contains("Usuario bloqueado"));
    }

    // ---------- roles ----------

    @Test
    void cadastroEListagemExigemRoleManutencao() throws Exception {
        String json = "{\"username\":\"zeca\",\"senha\":\"zeca1\"}";
        assertEquals(401, call("POST", "/", json, null).statusCode());
        assertEquals(401, call("POST", "/", json, "manut:errada").statusCode());
        assertEquals(403, call("POST", "/", json, ADMIN).statusCode());

        assertEquals(401, call("GET", "/", null, null).statusCode());
        assertEquals(403, call("GET", "/", null, ADMIN).statusCode());

        String u = novoUsuario("abc123");
        HttpResponse<String> r = call("GET", "/", null, MANUT);
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("\"username\":\"" + u + "\""));
        assertTrue(r.body().contains("\"username\":\"joao\""));
        assertTrue(!r.body().contains("senha"), "a senha nao deve ser retornada");

        assertEquals(409, call("POST", "/", "{\"username\":\"" + u + "\",\"senha\":\"x\"}", MANUT).statusCode());
        assertEquals(400, call("POST", "/", "{\"username\":\"x\",\"senha\":\"12345678901\"}", MANUT).statusCode());
    }

    @Test
    void unlockExigeRoleAdmin() throws Exception {
        assertEquals(401, call("PUT", "/unlock/joao", null, null).statusCode());
        assertEquals(403, call("PUT", "/unlock/joao", null, MANUT).statusCode());
        assertEquals(404, call("PUT", "/unlock/naoexiste", null, ADMIN).statusCode());
        assertEquals(200, call("PUT", "/unlock/joao", null, ADMIN).statusCode());
    }

    // ---------- observabilidade e documentacao ----------

    @Test
    void metricasDeLogin() throws Exception {
        double validos = metrica("login_validos_total");
        double invalidos = metrica("login_invalidos_total");
        double bloqueados = metrica("usuarios_bloqueados");

        String u = novoUsuario("abc123");
        login(u, "abc123");
        login(u, "e1");
        login(u, "e2"); // bloqueia

        assertEquals(validos + 1, metrica("login_validos_total"));
        assertEquals(invalidos + 2, metrica("login_invalidos_total"));
        assertEquals(bloqueados + 1, metrica("usuarios_bloqueados"));

        call("PUT", "/unlock/" + u, null, ADMIN);
        assertEquals(bloqueados, metrica("usuarios_bloqueados"));
    }

    @Test
    void documentacaoOpenApiESwagger() throws Exception {
        HttpResponse<String> r = call("GET", "/v3/api-docs", null, null);
        assertEquals(200, r.statusCode());
        for (String p : new String[] { "\"/login\"", "\"/trocarsenha/{userid}\"", "\"/\"", "\"/unlock/{userid}\"",
                "basicAuth" }) {
            assertTrue(r.body().contains(p), "faltando na documentacao: " + p);
        }
        assertEquals(200, call("GET", "/swagger-ui/index.html", null, null).statusCode());
    }
}
