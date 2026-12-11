package com.fazpramim.repertoire.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SavedRepertoireRepository extends JpaRepository<SavedRepertoireModel, UUID> {
    List<SavedRepertoireModel> findAllByAccountIdOrderByCreatedAtDesc(UUID accountId);
    Optional<SavedRepertoireModel> findByRepertoireIdAndAccountId(UUID repertoireId, UUID accountId);
}
