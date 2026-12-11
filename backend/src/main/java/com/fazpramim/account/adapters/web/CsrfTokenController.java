package com.fazpramim.account.adapters.web;

import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/csrf-tokens/current")
public class CsrfTokenController {
    @GetMapping
    public ResponseEntity<CsrfToken> current(CsrfToken token) {
        return ResponseEntity.ok(token);
    }
}
