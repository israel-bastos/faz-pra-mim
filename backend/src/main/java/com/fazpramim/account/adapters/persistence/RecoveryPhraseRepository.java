package com.fazpramim.account.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RecoveryPhraseRepository extends JpaRepository<RecoveryPhraseModel, UUID> { }
