package com.iba.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:iba;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.jpa.hibernate.ddl-auto=create-drop",
    "IBA_ADMIN_USER=exemplo", "IBA_ADMIN_PASSWORD=senha-ficticia-teste", "IBA_PUBLIC_ORIGIN="
})
class AcessoHttpTest {
    @Value("${local.server.port}") int port;
    private HttpClient http;
    private String base;

    @BeforeEach
    void iniciar() {
        base = "http://127.0.0.1:" + port;
        http = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
    }

    private HttpRequest.Builder url(String path) { return HttpRequest.newBuilder(URI.create(base + path)); }

    private HttpResponse<String> enviar(HttpRequest.Builder b) throws Exception {
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String token() throws Exception { return enviar(url("/auth/csrf")).body(); }

    private HttpResponse<String> entrar(String senha) throws Exception {
        return enviar(url("/login").header("Origin", base)
                .header("Content-Type", "application/x-www-form-urlencoded").header("X-CSRF-TOKEN", token())
                .POST(HttpRequest.BodyPublishers.ofString("username=exemplo&password=" + senha)));
    }

    private void autenticar() throws Exception {
        assertEquals(302, entrar("senha-ficticia-teste").statusCode());
        assertEquals(200, enviar(url("/api/alunos")).statusCode());
    }

    @Test
    void credenciaisObrigatoriasSemSenhaPadrao() {
        SecurityConfig config = new SecurityConfig();
        assertThrows(IllegalStateException.class, () -> config.administrador("", "", config.passwordEncoder()));
        assertThrows(IllegalStateException.class, () -> config.administrador("admin", "curta", config.passwordEncoder()));
        assertThrows(IllegalStateException.class, () -> new OrigemFilter("https://*.example.org"));
    }

    @Test
    void acessoAnonimoESenhaIncorretaNaoLiberamDados() throws Exception {
        assertEquals(200, enviar(url("/healthz")).statusCode());
        assertEquals(302, enviar(url("/")).statusCode());
        // no-referrer faz navegadores enviarem Origin null no POST do formulário.
        assertEquals("same-origin", enviar(url("/login.html")).headers().firstValue("referrer-policy").orElseThrow());
        assertEquals(401, enviar(url("/api/alunos")).statusCode());
        assertTrue(entrar("incorreta").headers().firstValue("location").orElseThrow().endsWith("?erro"));
        assertEquals(401, enviar(url("/api/professores")).statusCode());
    }

    @Test
    void indicadoresExigemSessaoEDevolvemListaVaziaSemMatriculas() throws Exception {
        String recurso = "/api/relatorios/indicadores";
        assertEquals(401, enviar(url(recurso)).statusCode());
        autenticar();
        var resposta = enviar(url(recurso));
        assertEquals(200, resposta.statusCode());
        assertEquals("[]", resposta.body());
    }

    @Test
    void loginLogoutEProtecaoContraEscritaSemToken() throws Exception {
        autenticar();
        assertEquals(403, enviar(url("/api/alunos").POST(HttpRequest.BodyPublishers.ofString("{}"))).statusCode());
        assertEquals(204, enviar(url("/logout").header("X-CSRF-TOKEN", token())
                .POST(HttpRequest.BodyPublishers.noBody())).statusCode());
        assertEquals(401, enviar(url("/api/alunos")).statusCode());
    }

    @Test
    void rejeitaOrigemExternaEmLeituraEscritaEPreflight() throws Exception {
        autenticar();
        for (String origem : new String[]{"null", "https://outro.example", base + "/rota", "http://127.0.0.1:1"}) {
            var resposta = enviar(url("/api/alunos").header("Origin", origem));
            assertEquals(403, resposta.statusCode());
            assertTrue(resposta.headers().firstValue("access-control-allow-origin").isEmpty());
        }
        assertEquals(403, enviar(url("/api/alunos").header("Origin", "https://outro.example")
                .header("Access-Control-Request-Method", "POST")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())).statusCode());
        assertEquals(403, enviar(url("/api/alunos").header("Origin", "https://outro.example")
                .header("X-CSRF-TOKEN", token()).header("X-IBA-Request", "1").header("Sec-Fetch-Site", "same-origin")
                .POST(HttpRequest.BodyPublishers.ofString("{}"))).statusCode());
    }

    private int cadastrar(String corpo) throws Exception {
        return enviar(url("/api/alunos").header("Content-Type", "application/json").header("Origin", base)
                .header("X-CSRF-TOKEN", token()).POST(HttpRequest.BodyPublishers.ofString(corpo))).statusCode();
    }

    @Test
    void validaNaApiMesmoSemJavaScriptEMascaraListagem() throws Exception {
        autenticar();
        assertEquals(400, cadastrar("{\"nome\":\"Teste\",\"cpf\":\"00000000000\"}"));
        String dto = "{\"nome\":\"Teste\",\"cpf\":\"529.982.247-25\",\"email\":\"nome@example.org\"}";
        assertEquals(201, cadastrar(dto));
        assertEquals(400, cadastrar(dto.replace("529.982.247-25", "52998224725")));
        var lista = enviar(url("/api/alunos"));
        assertTrue(lista.headers().firstValue("cache-control").orElseThrow().contains("no-store"));
        assertTrue(lista.body().contains("documentoMascarado"));
        assertFalse(lista.body().contains("52998224725"));
        assertFalse(lista.body().contains("nome@example.org"));
    }
}
