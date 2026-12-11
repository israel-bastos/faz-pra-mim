package com.fazpramim.repertoire.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RepertoireDraftRepository extends JpaRepository<RepertoireDraftModel, UUID> {
    Optional<RepertoireDraftModel> findByAccountId(UUID accountId);
}
