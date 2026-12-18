package com.fazpramim.account.adapters.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;

public record RegisterAccountRecordDto(
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank String password,
        @NotBlank @Size(max = 160) String artisticName,
        @NotBlank @Size(max = 160) String locality,
        @NotBlank @Size(max = 32) String phone,
        @NotBlank String recoveryPhrase
) { }
