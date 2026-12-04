package com.hardwarestore.pos.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class PasswordHashInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;

    public PasswordHashInitializer(JdbcTemplate jdbc, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        set("admin@hardware-store.test", "Admin2026!");
        set("seller@hardware-store.test", "Seller2026!");
        set("customer@hardware-store.test", "Customer2026!");
    }

    private void set(String email, String rawPassword) {
        jdbc.update("""
            UPDATE hardware_store.app_user
            SET password_hash = ?
            WHERE email = ? AND password_hash = 'PENDING_BCRYPT_HASH'
            """, encoder.encode(rawPassword), email);
    }
}