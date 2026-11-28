package com.orderinventory.services;

import com.orderinventory.models.RefreshTokenEntity;
import com.orderinventory.models.UserEntity;
import com.orderinventory.repositorys.RefreshTokenRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshTokenService {
    private static final Duration LIFETIME = Duration.ofDays(7);
    private final SecureRandom random = new SecureRandom();
    private final RefreshTokenRepository repository;

    public RefreshTokenService(RefreshTokenRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public String issueFor(UserEntity user) {
        return create(user, UUID.randomUUID());
    }

    @Transactional
    public Rotation rotate(String rawToken) {
        RefreshTokenEntity old = repository.findByTokenHashForUpdate(hash(rawToken))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));
        OffsetDateTime now = OffsetDateTime.now();
        if (old.getRevokedAt() != null) {
            repository.revokeActiveFamily(old.getFamilyId(), now);
            return new Rotation(null, null);
        }
        if (!old.getExpiresAt().isAfter(now) || !"ACTIVE".equals(old.getUser().getStatus())) {
            old.setRevokedAt(now);
            return new Rotation(null, null);
        }

        old.setRevokedAt(now);
        String replacement = create(old.getUser(), old.getFamilyId());
        return new Rotation(old.getUser(), replacement);
    }

    private String create(UserEntity user, UUID familyId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshTokenEntity token = new RefreshTokenEntity();
        token.setUser(user);
        token.setFamilyId(familyId);
        token.setTokenHash(hash(raw));
        token.setExpiresAt(OffsetDateTime.now().plus(LIFETIME));
        repository.save(token);
        return raw;
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    public record Rotation(UserEntity user, String refreshToken) {
        public boolean valid() { return user != null; }
    }
}
