package com.fazpramim.account.adapters.web;

import com.fazpramim.account.application.AccountAuthenticationService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessions/current")
public class CurrentSessionController {
    private final AccountAuthenticationService service;
    public CurrentSessionController(AccountAuthenticationService service) { this.service = service; }
    @DeleteMapping
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        Cookie[] cookies = request.getCookies();
        String refresh = null;
        if (cookies != null) for (Cookie cookie : cookies) if ("REFRESH-TOKEN".equals(cookie.getName())) refresh = cookie.getValue();
        service.logout(refresh, response);
        return ResponseEntity.ok().build();
    }
}
