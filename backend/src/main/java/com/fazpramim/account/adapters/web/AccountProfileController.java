package com.fazpramim.account.adapters.web;

import com.fazpramim.account.adapters.persistence.AccountProfileModel;
import com.fazpramim.account.application.AccountAuthenticationService;
import jakarta.validation.Valid;
import org.springframework.beans.BeanUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/account-profiles/current")
public class AccountProfileController {
    private final AccountAuthenticationService service;
    public AccountProfileController(AccountAuthenticationService service) { this.service = service; }

    @GetMapping
    public ResponseEntity<AccountProfileModel> get(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.getProfile(UUID.fromString(jwt.getSubject())));
    }

    @PutMapping
    public ResponseEntity<AccountProfileModel> update(@AuthenticationPrincipal Jwt jwt,
                                                       @RequestBody @Valid UpdateProfileRecordDto input) {
        AccountProfileModel profile = service.getProfile(UUID.fromString(jwt.getSubject()));
        BeanUtils.copyProperties(input, profile, "email");
        return ResponseEntity.ok(service.updateProfile(UUID.fromString(jwt.getSubject()), input.email(),
                input.artisticName(), input.locality(), input.phone()));
    }
}
