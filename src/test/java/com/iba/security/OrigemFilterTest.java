package com.iba.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.junit.jupiter.api.Assertions.*;

class OrigemFilterTest {
    private final OrigemFilter filter = new OrigemFilter("https://iba.example.org/");
    private int enviar(String origem) throws Exception {
        var req = new MockHttpServletRequest("POST", "/api/alunos");
        req.setServerName("interno");
        req.setServerPort(8181);
        req.addHeader("Origin", origem);
        var res = new MockHttpServletResponse();
        filter.doFilter(req, res, (request, response) -> res.setStatus(204));
        return res.getStatus();
    }

    @Test
    void aceitaOrigemHttpsConfiguradaMesmoAtrasDeProxy() throws Exception {
        assertEquals(204, enviar("https://iba.example.org"));
        assertEquals(204, enviar("https://iba.example.org:443"));
    }

    @Test
    void bloqueiaEsquemaPortaSubdominioECredenciaisDivergentes() throws Exception {
        assertEquals(403, enviar("http://iba.example.org"));
        assertEquals(403, enviar("https://iba.example.org:8443"));
        assertEquals(403, enviar("https://sub.iba.example.org"));
        assertEquals(403, enviar("https://outro@iba.example.org"));
    }
}
