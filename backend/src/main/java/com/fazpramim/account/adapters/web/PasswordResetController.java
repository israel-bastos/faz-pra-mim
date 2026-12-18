package com.fazpramim.account.adapters.web;

import com.fazpramim.account.application.AccountAuthenticationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/password-resets")
public class PasswordResetController {
    private final AccountAuthenticationService service;
    public PasswordResetController(AccountAuthenticationService service) { this.service = service; }
    @PostMapping
    public ResponseEntity<Void> reset(@RequestBody @Valid ResetPasswordRecordDto input, HttpServletRequest request) {
        service.resetPassword(input.email(), input.recoveryPhrase(), input.newPassword(), request.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
