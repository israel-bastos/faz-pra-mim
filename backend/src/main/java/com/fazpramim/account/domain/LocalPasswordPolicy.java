package com.fazpramim.account.domain;

import com.fazpramim.common.domain.DomainErrorCode;
import com.fazpramim.common.domain.DomainValidationException;

public final class LocalPasswordPolicy {

    public void validate(String password) {
        if (password == null || !password.matches("[A-Za-z0-9]{6}")
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*[0-9].*")
                || hasSequentialRun(password)) {
            throw new DomainValidationException(DomainErrorCode.ACCOUNT_PASSWORD_INVALID);
        }
    }

    private boolean hasSequentialRun(String password) {
        String normalized = password.toLowerCase(java.util.Locale.ROOT);
        for (int index = 0; index < normalized.length() - 2; index++) {
            char first = normalized.charAt(index);
            char second = normalized.charAt(index + 1);
            char third = normalized.charAt(index + 2);
            if ((second == first + 1 && third == second + 1)
                    || (second == first - 1 && third == second - 1)) {
                return true;
            }
        }
        return false;
    }
}
