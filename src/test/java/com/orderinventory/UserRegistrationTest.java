package com.orderinventory;

import com.orderinventory.dto.UserDTO;
import com.orderinventory.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class UserRegistrationTest {
    @Autowired private UserService service;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void registrationHashesPasswordAndRejectsDuplicateEmail() {
        String email = "registration-" + UUID.randomUUID() + "@example.test";
        String password = "example-password-123";
        try {
            UserDTO.Response user = service.create(
                    new UserDTO.Create("Example User", email.toUpperCase(), password, null, null));

            assertNotNull(user.id());
            assertEquals(email, user.email());
            assertEquals("CUSTOMER", user.role());
            assertEquals("ACTIVE", user.status());
            assertNotNull(user.createdAt());

            String storedHash = jdbc.queryForObject(
                    "SELECT password_hash FROM users WHERE id = ?", String.class, user.id());
            assertNotNull(storedHash);
            assertFalse(password.equals(storedHash));
            assertTrue(passwordEncoder.matches(password, storedHash));

            ResponseStatusException duplicate = assertThrows(ResponseStatusException.class,
                    () -> service.create(new UserDTO.Create("Another User", email, password, null, null)));
            assertEquals(HttpStatus.CONFLICT, duplicate.getStatusCode());
            assertEquals(1, jdbc.queryForObject(
                    "SELECT COUNT(*) FROM users WHERE email = ?", Integer.class, email));
        } finally {
            jdbc.update("DELETE FROM users WHERE email = ?", email);
        }
    }
}
