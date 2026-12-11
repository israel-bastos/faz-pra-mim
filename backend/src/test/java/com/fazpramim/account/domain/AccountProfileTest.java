package com.fazpramim.account.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountProfileTest {

    @Test
    void createsProfileWithAllApprovedFields() {
        UUID accountId = UUID.randomUUID();

        AccountProfile profile = AccountProfile.create(
                accountId, "Banda Horizonte", "contato@horizonte.com", "São Paulo, SP", "+5511999999999"
        );

        assertEquals(accountId, profile.getAccountId());
        assertEquals("Banda Horizonte", profile.getArtisticName());
        assertEquals("contato@horizonte.com", profile.getEmail());
        assertEquals("São Paulo, SP", profile.getLocality());
        assertEquals("+5511999999999", profile.getPhone());
    }

    @Test
    void rejectsBlankArtisticName() {
        assertThrows(IllegalArgumentException.class, () -> AccountProfile.create(
                UUID.randomUUID(), " ", "artista@example.com", "Rio de Janeiro, RJ", "21999999999"
        ));
    }

    @Test
    void updatesProfileWithoutChangingAccountIdentity() {
        UUID accountId = UUID.randomUUID();
        AccountProfile profile = AccountProfile.create(
                accountId, "Nome antigo", "antigo@example.com", "São Paulo, SP", "11999999999"
        );

        profile.updateDetails("Nome novo", "novo@example.com", "Campinas, SP", "19999999999");

        assertEquals(accountId, profile.getAccountId());
        assertEquals("Nome novo", profile.getArtisticName());
        assertEquals("novo@example.com", profile.getEmail());
        assertEquals("Campinas, SP", profile.getLocality());
        assertEquals("19999999999", profile.getPhone());
    }
}
