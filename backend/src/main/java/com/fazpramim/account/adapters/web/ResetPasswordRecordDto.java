package com.fazpramim.account.adapters.web;

import jakarta.validation.constraints.NotBlank;

public record ResetPasswordRecordDto(@NotBlank String token, @NotBlank String newPassword) { }
