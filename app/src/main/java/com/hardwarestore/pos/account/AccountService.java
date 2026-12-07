package com.hardwarestore.pos.account;

import java.nio.charset.StandardCharsets;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hardwarestore.pos.entity.AppUser;
import com.hardwarestore.pos.repository.AppUserRepository;

@Service
public class AccountService {

    private static final int MIN_LENGTH = 10;

    private final JdbcTemplate jdbc;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    public AccountService(JdbcTemplate jdbc, AppUserRepository users, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public void changePassword(String email, String current, String next, String confirm) {
        if (next == null || next.length() < MIN_LENGTH) {
            throw new IllegalArgumentException("La nueva contraseña debe tener al menos " + MIN_LENGTH + " caracteres.");
        }
        if (next.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("La nueva contraseña es demasiado larga (máximo 72 caracteres).");
        }
        if (!next.equals(confirm)) {
            throw new IllegalArgumentException("La confirmación no coincide con la nueva contraseña.");
        }
        AppUser user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        if (current == null || !encoder.matches(current, user.getPasswordHash())) {
            throw new IllegalArgumentException("La contraseña actual no es correcta.");
        }
        if (encoder.matches(next, user.getPasswordHash())) {
            throw new IllegalArgumentException("La nueva contraseña debe ser distinta de la actual.");
        }
        jdbc.update("UPDATE hardware_store.app_user SET password_hash = ? WHERE id = ?",
                encoder.encode(next), user.getId());
    }
}
