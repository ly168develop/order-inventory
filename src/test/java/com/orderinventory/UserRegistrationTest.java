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

@SpringBootTest(properties = "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=")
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
            jdbc.update("DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM users WHERE email = ?)", email);
            jdbc.update("DELETE FROM users WHERE email = ?", email);
        }
    }

    @Test
    void loginChecksPasswordAndAccountStatus() {
        String email = "login-" + UUID.randomUUID() + "@example.test";
        String password = "example-password-123";
        try {
            UserDTO.Response created = service.create(
                    new UserDTO.Create("Login User", email, password, null, null));

            UserDTO.LoginResponse login = service.login(new UserDTO.Login(email.toUpperCase(), password));
            assertNotNull(login.accessToken());
            assertNotNull(login.refreshToken());
            assertEquals("Bearer", login.tokenType());
            UserDTO.Response loggedIn = login.user();
            assertEquals(created.id(), loggedIn.id());
            assertNotNull(loggedIn.lastLoginAt());
            assertNotNull(jdbc.queryForObject(
                    "SELECT last_login_at FROM users WHERE id = ?", Object.class, created.id()));

            ResponseStatusException wrongPassword = assertThrows(ResponseStatusException.class,
                    () -> service.login(new UserDTO.Login(email, "wrong-password")));
            assertEquals(HttpStatus.UNAUTHORIZED, wrongPassword.getStatusCode());

            ResponseStatusException missingEmail = assertThrows(ResponseStatusException.class,
                    () -> service.login(new UserDTO.Login("missing-" + email, password)));
            assertEquals(HttpStatus.UNAUTHORIZED, missingEmail.getStatusCode());

            jdbc.update("UPDATE users SET status = 'INACTIVE' WHERE id = ?", created.id());
            ResponseStatusException inactive = assertThrows(ResponseStatusException.class,
                    () -> service.login(new UserDTO.Login(email, password)));
            assertEquals(HttpStatus.FORBIDDEN, inactive.getStatusCode());
        } finally {
            jdbc.update("DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM users WHERE email = ?)", email);
            jdbc.update("DELETE FROM users WHERE email = ?", email);
        }
    }

    @Test
    void refreshRotatesTokenAndRejectsReplay() {
        String email = "refresh-" + UUID.randomUUID() + "@example.test";
        String password = "example-password-123";
        try {
            service.create(new UserDTO.Create("Refresh User", email, password, null, null));
            UserDTO.LoginResponse login = service.login(new UserDTO.Login(email, password));
            UserDTO.LoginResponse refreshed = service.refresh(new UserDTO.Refresh(login.refreshToken()));
            assertFalse(login.refreshToken().equals(refreshed.refreshToken()));
            assertNotNull(refreshed.accessToken());

            ResponseStatusException replay = assertThrows(ResponseStatusException.class,
                    () -> service.refresh(new UserDTO.Refresh(login.refreshToken())));
            assertEquals(HttpStatus.UNAUTHORIZED, replay.getStatusCode());

            ResponseStatusException familyRevoked = assertThrows(ResponseStatusException.class,
                    () -> service.refresh(new UserDTO.Refresh(refreshed.refreshToken())));
            assertEquals(HttpStatus.UNAUTHORIZED, familyRevoked.getStatusCode());
        } finally {
            jdbc.update("DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM users WHERE email = ?)", email);
            jdbc.update("DELETE FROM users WHERE email = ?", email);
        }
    }
}
