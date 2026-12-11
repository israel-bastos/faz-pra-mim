package com.fazpramim.account.application;

import com.fazpramim.account.adapters.persistence.AccountProfileModel;
import com.fazpramim.account.adapters.persistence.AccountProfileRepository;
import com.fazpramim.account.adapters.persistence.LocalCredentialModel;
import com.fazpramim.account.adapters.persistence.LocalCredentialRepository;
import com.fazpramim.account.domain.LocalPasswordPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LocalDevelopmentAccountSeederTest {
    private static final String EMAIL = "admin@local.test";
    private static final String PASSWORD = "Admin1";

    @Mock
    private AccountProfileRepository profiles;
    @Mock
    private LocalCredentialRepository credentials;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private LocalPasswordPolicy passwordPolicy;

    private LocalDevelopmentAccountSeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new LocalDevelopmentAccountSeeder(
                profiles, credentials, passwordEncoder, passwordPolicy, EMAIL, PASSWORD);
    }

    @Test
    void createsConfirmedLocalAccountWithEncodedPasswordWhenMissing() throws Exception {
        UUID accountId = UUID.randomUUID();
        when(profiles.existsByEmail(EMAIL)).thenReturn(false);
        when(profiles.save(any(AccountProfileModel.class))).thenAnswer(invocation -> {
            AccountProfileModel profile = invocation.getArgument(0);
            profile.setAccountId(accountId);
            return profile;
        });
        when(passwordEncoder.encode(PASSWORD)).thenReturn("encoded-password");

        seeder.run(new DefaultApplicationArguments());

        ArgumentCaptor<AccountProfileModel> profileCaptor = ArgumentCaptor.forClass(AccountProfileModel.class);
        verify(profiles).save(profileCaptor.capture());
        assertEquals(EMAIL, profileCaptor.getValue().getEmail());
        assertEquals(true, profileCaptor.getValue().isEmailConfirmed());

        ArgumentCaptor<LocalCredentialModel> credentialCaptor = ArgumentCaptor.forClass(LocalCredentialModel.class);
        verify(credentials).save(credentialCaptor.capture());
        assertEquals(accountId, credentialCaptor.getValue().getAccountId());
        assertEquals("encoded-password", credentialCaptor.getValue().getPasswordHash());
        verify(passwordPolicy).validate(PASSWORD);
    }

    @Test
    void leavesExistingAccountUntouched() throws Exception {
        when(profiles.existsByEmail(EMAIL)).thenReturn(true);

        seeder.run(new DefaultApplicationArguments());

        verify(profiles, never()).save(any(AccountProfileModel.class));
        verify(credentials, never()).save(any(LocalCredentialModel.class));
        verify(passwordEncoder, never()).encode(any());
        verify(passwordPolicy, never()).validate(any());
    }

    @Test
    void defaultLocalPasswordCompliesWithProductPolicy() {
        new LocalPasswordPolicy().validate(PASSWORD);
    }
}
