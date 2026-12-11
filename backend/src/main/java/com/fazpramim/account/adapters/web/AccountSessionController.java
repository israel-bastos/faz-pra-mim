package com.fazpramim.account.adapters.web;

import com.fazpramim.account.application.AccountAuthenticationService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/account-sessions")
public class AccountSessionController {
    private final AccountAuthenticationService service;
    public AccountSessionController(AccountAuthenticationService service) { this.service = service; }
    @PostMapping
    public ResponseEntity<Void> login(@RequestBody @Valid LoginRecordDto input, HttpServletResponse response) {
        service.login(input.email(), input.password(), response);
        return ResponseEntity.ok().build();
    }
}
