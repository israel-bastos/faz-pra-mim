package com.fazpramim.repertoire.adapters.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;
public interface AiRepertoireDraftRepository extends JpaRepository<AiRepertoireDraftModel, UUID> {
    Optional<AiRepertoireDraftModel> findByAccountId(UUID accountId);
}
