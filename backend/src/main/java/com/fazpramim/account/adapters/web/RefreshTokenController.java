package com.fazpramim.account.adapters.web;

import com.fazpramim.account.application.AccountAuthenticationService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/refresh-tokens")
public class RefreshTokenController {
    private final AccountAuthenticationService service;
    public RefreshTokenController(AccountAuthenticationService service) { this.service = service; }
    @PostMapping
    public ResponseEntity<Void> refresh(HttpServletRequest request, HttpServletResponse response) {
        service.refresh(cookie(request, "REFRESH-TOKEN"), response);
        return ResponseEntity.ok().build();
    }
    private String cookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) if (name.equals(cookie.getName())) return cookie.getValue();
        return null;
    }
}
