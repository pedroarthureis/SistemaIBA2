package com.iba.controller;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SessaoController {
    @GetMapping("/auth/csrf")
    public String csrf(CsrfToken csrf) {
        return csrf.getToken();
    }

    @GetMapping("/healthz")
    public String health() {
        return "ok";
    }
}
