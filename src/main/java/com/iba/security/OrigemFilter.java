package com.iba.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.net.URI;
import java.util.Set;

final class OrigemFilter extends OncePerRequestFilter {
    private static final Set<String> LOCAL = Set.of("localhost", "127.0.0.1", "[::1]");
    private final URI publica;

    OrigemFilter(String origem) {
        publica = origem.isBlank() ? null : URI.create(origem.strip());
        if (publica != null && (!valida(publica) ||
                (!"https".equalsIgnoreCase(publica.getScheme()) && !LOCAL.contains(publica.getHost())))) {
            throw new IllegalStateException("IBA_PUBLIC_ORIGIN deve conter a origem HTTPS do aplicativo.");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        res.setHeader("Cache-Control", "no-store");
        res.setHeader("Referrer-Policy", "same-origin");
        String valor = req.getHeader("Origin");
        if ((valor != null && (!aceita(valor, req) || java.util.Collections.list(req.getHeaders("Origin")).size() != 1))
                || (req.getRequestURI().startsWith("/api/") && "cross-site".equals(req.getHeader("Sec-Fetch-Site")))) {
            res.setStatus(403);
            return;
        }
        chain.doFilter(req, res);
    }

    private boolean aceita(String valor, HttpServletRequest req) {
        try {
            URI origem = URI.create(valor);
            if (!valida(origem)) return false;
            if (publica != null) {
                return origem.getScheme().equalsIgnoreCase(publica.getScheme())
                    && origem.getHost().equalsIgnoreCase(publica.getHost()) && porta(origem) == porta(publica);
            }
            return LOCAL.contains(origem.getHost()) && origem.getHost().equalsIgnoreCase(req.getServerName())
                && origem.getScheme().equalsIgnoreCase(req.getScheme()) && porta(origem) == req.getServerPort();
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static boolean valida(URI uri) {
        return uri.getHost() != null && uri.getRawUserInfo() == null && uri.getRawFragment() == null
            && uri.getRawQuery() == null && (uri.getRawPath().isEmpty() || "/".equals(uri.getRawPath()))
            && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
            && uri.getPort() != 0 && uri.getPort() <= 65535;
    }

    private static int porta(URI uri) {
        return uri.getPort() >= 0 ? uri.getPort() : ("https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80);
    }
}
