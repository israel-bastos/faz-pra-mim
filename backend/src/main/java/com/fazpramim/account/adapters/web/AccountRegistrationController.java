package com.fazpramim.account.adapters.web;

import com.fazpramim.account.adapters.persistence.AccountProfileModel;
import com.fazpramim.account.application.AccountAuthenticationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api/account-profiles")
public class AccountRegistrationController {
    private final AccountAuthenticationService service;
    public AccountRegistrationController(AccountAuthenticationService service) { this.service = service; }
    @PostMapping
    public ResponseEntity<AccountProfileModel> register(@RequestBody @Valid RegisterAccountRecordDto input, HttpServletResponse response) {
        AccountProfileModel profile = service.register(input.email(), input.password(), input.artisticName(), input.locality(),
                input.phone(), input.recoveryPhrase(), response);
        return ResponseEntity.status(HttpStatus.CREATED).body(profile);
    }
}
