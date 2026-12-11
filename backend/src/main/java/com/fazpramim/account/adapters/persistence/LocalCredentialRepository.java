package com.fazpramim.account.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface LocalCredentialRepository extends JpaRepository<LocalCredentialModel, UUID> {
    Optional<LocalCredentialModel> findByAccountId(UUID accountId);
}
