package com.fazpramim.account.adapters.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "tb_account_profiles")
public class AccountProfileModel implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "email", nullable = false, unique = true, length = 320)
    private String email;

    @Column(name = "pending_email", unique = true, nullable = true, length = 320)
    private String pendingEmail;

    @Column(name = "artistic_name", nullable = false, length = 160)
    private String artisticName;

    @Column(name = "locality", nullable = false, length = 160)
    private String locality;

    @Column(name = "phone", nullable = false, length = 32)
    private String phone;

    @Column(name = "email_confirmed", nullable = false)
    private boolean emailConfirmed;

    public AccountProfileModel() { }
    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPendingEmail() { return pendingEmail; }
    @JsonIgnore
    public void setPendingEmail(String pendingEmail) { this.pendingEmail = pendingEmail; }
    public String getArtisticName() { return artisticName; }
    public void setArtisticName(String artisticName) { this.artisticName = artisticName; }
    public String getLocality() { return locality; }
    public void setLocality(String locality) { this.locality = locality; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isEmailConfirmed() { return emailConfirmed; }
    @JsonIgnore
    public void setEmailConfirmed(boolean emailConfirmed) { this.emailConfirmed = emailConfirmed; }
}
