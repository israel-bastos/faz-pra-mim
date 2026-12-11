package com.fazpramim.account.adapters.web;

import com.fazpramim.account.adapters.persistence.AccountProfileModel;
import com.fazpramim.account.application.AccountAuthenticationService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/email-confirmations")
public class EmailConfirmationController {
    private final AccountAuthenticationService service;
    public EmailConfirmationController(AccountAuthenticationService service) { this.service = service; }
    @PostMapping
    public ResponseEntity<Void> resend(@RequestBody @Valid EmailRecordDto input) {
        service.resendConfirmation(input.email());
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }
    @PostMapping("/current")
    public ResponseEntity<AccountProfileModel> confirm(@RequestBody @Valid TokenRecordDto input, HttpServletResponse response) {
        return ResponseEntity.ok(service.confirmEmail(input.token(), response));
    }
}
