package com.workshopmanager.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo & !keycloak")
@RequiredArgsConstructor
class DemoUsers implements CommandLineRunner {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Override
    @Transactional
    public void run(String... args) {
        createIfMissing("admin", "admin123", Role.ADMIN);
        createIfMissing("mechanic", "mechanic123", Role.MECHANIC);
    }

    private void createIfMissing(String username, String password, Role role) {
        if (users.findByUsername(username).isEmpty()) {
            users.save(new User(username, encoder.encode(password), role));
        }
    }
}
