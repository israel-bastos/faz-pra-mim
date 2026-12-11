package com.fazpramim.common.domain;

import java.util.Objects;

public final class DomainValidationException extends IllegalArgumentException {

    private final DomainErrorCode errorCode;

    public DomainValidationException(DomainErrorCode errorCode) {
        super(Objects.requireNonNull(errorCode).name());
        this.errorCode = errorCode;
    }

    public DomainErrorCode getErrorCode() {
        return errorCode;
    }
}
