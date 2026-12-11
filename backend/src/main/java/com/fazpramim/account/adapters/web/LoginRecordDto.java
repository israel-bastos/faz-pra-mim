package com.fazpramim.account.adapters.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRecordDto(@NotBlank @Email @Size(max = 320) String email, @NotBlank String password) { }
