package com.fazpramim.account.adapters.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "tb_recovery_phrases")
public class RecoveryPhraseModel implements Serializable {
    @Id
    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "phrase_hash", nullable = false, length = 100)
    private String phraseHash;

    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public String getPhraseHash() { return phraseHash; }
    public void setPhraseHash(String phraseHash) { this.phraseHash = phraseHash; }
}
