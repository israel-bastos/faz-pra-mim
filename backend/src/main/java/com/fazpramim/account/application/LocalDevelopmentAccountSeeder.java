package com.fazpramim.account.application;

import com.fazpramim.account.adapters.persistence.AccountProfileModel;
import com.fazpramim.account.adapters.persistence.AccountProfileRepository;
import com.fazpramim.account.adapters.persistence.LocalCredentialModel;
import com.fazpramim.account.adapters.persistence.LocalCredentialRepository;
import com.fazpramim.account.domain.LocalPasswordPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("local")
public class LocalDevelopmentAccountSeeder implements ApplicationRunner {
    private final AccountProfileRepository profiles;
    private final LocalCredentialRepository credentials;
    private final PasswordEncoder passwordEncoder;
    private final LocalPasswordPolicy passwordPolicy;
    private final String email;
    private final String password;

    public LocalDevelopmentAccountSeeder(
            AccountProfileRepository profiles,
            LocalCredentialRepository credentials,
            PasswordEncoder passwordEncoder,
            LocalPasswordPolicy passwordPolicy,
            @Value("${app.local-admin.email:admin@local.test}") String email,
            @Value("${app.local-admin.password:Admin1}") String password
    ) {
        this.profiles = profiles;
        this.credentials = credentials;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (profiles.existsByEmail(email)) return;

        passwordPolicy.validate(password);

        AccountProfileModel profile = new AccountProfileModel();
        profile.setEmail(email);
        profile.setArtisticName("Banda de Desenvolvimento");
        profile.setLocality("Ambiente local");
        profile.setPhone("0000000000");
        profile.setEmailConfirmed(true);
        AccountProfileModel savedProfile = profiles.save(profile);

        LocalCredentialModel credential = new LocalCredentialModel();
        credential.setAccountId(savedProfile.getAccountId());
        credential.setPasswordHash(passwordEncoder.encode(password));
        credential.setCredentialVersion(0);
        credentials.save(credential);
    }
}
