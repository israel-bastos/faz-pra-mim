package com.fazpramim.account.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;

public interface EmailTokenRepository extends JpaRepository<EmailTokenModel, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EmailTokenModel> findByTokenHashAndConsumedFalse(String tokenHash);
    void deleteAllByAccountIdAndTokenType(UUID accountId, String tokenType);
}
