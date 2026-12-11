package com.fazpramim.account.adapters.web;

import jakarta.validation.constraints.NotBlank;

public record TokenRecordDto(@NotBlank String token) { }
