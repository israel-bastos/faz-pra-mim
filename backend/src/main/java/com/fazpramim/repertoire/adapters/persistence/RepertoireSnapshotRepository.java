package com.fazpramim.repertoire.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RepertoireSnapshotRepository extends JpaRepository<RepertoireSnapshotModel, UUID> {
    List<RepertoireSnapshotModel> findAllByAccountIdOrderByCreatedAtDesc(UUID accountId);
}
