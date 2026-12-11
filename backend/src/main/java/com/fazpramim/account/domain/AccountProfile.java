package com.fazpramim.account.domain;

import java.util.UUID;
import com.fazpramim.common.domain.DomainErrorCode;
import com.fazpramim.common.domain.DomainValidationException;

public final class AccountProfile {

    private final UUID accountId;
    private String artisticName;
    private String email;
    private String locality;
    private String phone;

    private AccountProfile(UUID accountId, String artisticName, String email, String locality, String phone) {
        this.accountId = requireValue(accountId, DomainErrorCode.ACCOUNT_ID_REQUIRED);
        validateDetails(artisticName, email, locality, phone);
        this.artisticName = artisticName;
        this.email = email;
        this.locality = locality;
        this.phone = phone;
    }

    public static AccountProfile create(UUID accountId, String artisticName, String email, String locality, String phone) {
        return new AccountProfile(accountId, artisticName, email, locality, phone);
    }

    public void updateDetails(String artisticName, String email, String locality, String phone) {
        requireText(artisticName, DomainErrorCode.ACCOUNT_ARTISTIC_NAME_REQUIRED);
        requireText(email, DomainErrorCode.ACCOUNT_EMAIL_REQUIRED);
        requireText(locality, DomainErrorCode.ACCOUNT_LOCALITY_REQUIRED);
        requireText(phone, DomainErrorCode.ACCOUNT_PHONE_REQUIRED);
        this.artisticName = artisticName;
        this.email = email;
        this.locality = locality;
        this.phone = phone;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public String getArtisticName() {
        return artisticName;
    }

    public String getEmail() {
        return email;
    }

    public String getLocality() {
        return locality;
    }

    public String getPhone() {
        return phone;
    }

    private static void validateDetails(String artisticName, String email, String locality, String phone) {
        requireText(artisticName, DomainErrorCode.ACCOUNT_ARTISTIC_NAME_REQUIRED);
        requireText(email, DomainErrorCode.ACCOUNT_EMAIL_REQUIRED);
        requireText(locality, DomainErrorCode.ACCOUNT_LOCALITY_REQUIRED);
        requireText(phone, DomainErrorCode.ACCOUNT_PHONE_REQUIRED);
    }

    private static void requireText(String value, DomainErrorCode errorCode) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException(errorCode);
        }
    }

    private static <T> T requireValue(T value, DomainErrorCode errorCode) {
        if (value == null) {
            throw new DomainValidationException(errorCode);
        }
        return value;
    }
}
