package com.fazpramim.account.domain;

import com.fazpramim.common.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LocalPasswordPolicyTest {

    private final LocalPasswordPolicy policy = new LocalPasswordPolicy();

    @Test
    void acceptsSixAsciiLettersAndDigitsWithRepeatedCharacters() {
        assertDoesNotThrow(() -> policy.validate("AA11bb"));
    }

    @Test
    void rejectsPasswordsWithWrongLengthOrMissingCharacterCategories() {
        assertThrows(DomainValidationException.class, () -> policy.validate("abc12"));
        assertThrows(DomainValidationException.class, () -> policy.validate("abcdef"));
        assertThrows(DomainValidationException.class, () -> policy.validate("123456"));
        assertThrows(DomainValidationException.class, () -> policy.validate("ab12!c"));
    }

    @Test
    void rejectsAscendingOrDescendingRunsOfThreeLettersOrDigitsIgnoringCase() {
        assertThrows(DomainValidationException.class, () -> policy.validate("abC1x9"));
        assertThrows(DomainValidationException.class, () -> policy.validate("zyX1b5"));
        assertThrows(DomainValidationException.class, () -> policy.validate("aZ123b"));
        assertThrows(DomainValidationException.class, () -> policy.validate("x987ab"));
    }
}
