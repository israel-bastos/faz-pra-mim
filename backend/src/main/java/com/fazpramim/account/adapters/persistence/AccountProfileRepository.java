package com.fazpramim.account.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AccountProfileRepository extends JpaRepository<AccountProfileModel, UUID> {
    Optional<AccountProfileModel> findByEmail(String email);
    boolean existsByEmail(String email);
}
