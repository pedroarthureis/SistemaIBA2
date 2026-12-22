package com.iba.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;

@Configuration
public class SecurityConfig {
    private static void redirecionar(jakarta.servlet.http.HttpServletResponse response, String destino) {
        response.setStatus(302);
        response.setHeader("Location", destino);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService administrador(@Value("${IBA_ADMIN_USER:}") String user,
            @Value("${IBA_ADMIN_PASSWORD:}") String password, PasswordEncoder encoder) {
        if (user.isBlank() || password.isBlank() || password.length() < 12
                || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Configure IBA_ADMIN_USER e IBA_ADMIN_PASSWORD (mínimo 12 caracteres, máximo 72 bytes).");
        }
        var admin = User.withUsername(user.strip()).password(encoder.encode(password)).roles("ADMIN").build();
        return new InMemoryUserDetailsManager(admin);
    }

    @Bean
    ServletContextInitializer cookieSeguro(@Value("${IBA_PUBLIC_ORIGIN:}") String origin) {
        return context -> {
            if (origin.strip().regionMatches(true, 0, "https://", 0, 8)) {
                context.getSessionCookieConfig().setSecure(true);
            }
        };
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, @Value("${IBA_PUBLIC_ORIGIN:}") String origin) throws Exception {
        // A tela e a API são servidas na mesma origem. Nenhum domínio recebe permissão CORS.
        http.addFilterBefore(new OrigemFilter(origin), CsrfFilter.class)
            .authorizeHttpRequests(r -> r
                .requestMatchers("/login.html", "/js/login.js", "/auth/csrf", "/healthz").permitAll()
                .anyRequest().hasRole("ADMIN"))
            .requestCache(cache -> cache.disable())
            .formLogin(login -> login.loginPage("/login.html").loginProcessingUrl("/login")
                .successHandler((req, res, auth) -> redirecionar(res, "/"))
                .failureHandler((req, res, ex) -> redirecionar(res, "/login.html?erro")).permitAll())
            .logout(logout -> logout.logoutUrl("/logout").invalidateHttpSession(true)
                .deleteCookies("JSESSIONID").logoutSuccessHandler((req, res, auth) -> res.setStatus(204)))
            .exceptionHandling(errors -> errors.authenticationEntryPoint((req, res, ex) -> {
                if (req.getRequestURI().startsWith("/api/")) res.setStatus(401);
                else redirecionar(res, "/login.html");
            }));
        // CSRF da sessão também se aplica ao login e ao logout.
        return http.build();
    }
}
