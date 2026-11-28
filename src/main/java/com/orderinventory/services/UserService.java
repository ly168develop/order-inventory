package com.orderinventory.services;

import com.orderinventory.dto.UserDTO;
import com.orderinventory.models.UserEntity;
import com.orderinventory.repositorys.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class UserService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, RefreshTokenService refreshTokenService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    public List<UserDTO.Response> get() {
        List<UserEntity> results = repository.findAll();
        List<UserDTO.Response> users = results.stream()
                .map(this::toResponse)
                .toList();
        return users;
    }

    @Transactional
    public UserDTO.Response create(UserDTO.Create request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (repository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }

        UserEntity newUser = new UserEntity();
        newUser.setFullName(request.fullName().trim());
        newUser.setEmail(email);
        newUser.setPasswordHash(passwordEncoder.encode(request.password()));
        newUser.setPhone(request.phone());
        newUser.setAddress(request.address());

        try {
            return toResponse(repository.saveAndFlush(newUser));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists", ex);
        }
    }

    @Transactional
    public UserDTO.Response update(UserDTO.Update request, Long userId) {
        UserEntity user = findUserById(userId);
        boolean changed = false;

        if (request.fullName() != null && !Objects.equals(user.getFullName(), request.fullName())) {
            user.setFullName(request.fullName());
            changed = true;
        }
        if (request.email() != null) {
            String email = request.email().trim().toLowerCase(Locale.ROOT);
            if (!Objects.equals(user.getEmail(), email)) {
                if (repository.existsByEmailIgnoreCase(email)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
                }
                user.setEmail(email);
                changed = true;
            }
        }
        if (request.phone() != null && !Objects.equals(user.getPhone(), request.phone())) {
            user.setPhone(request.phone());
            changed = true;
        }
        if (request.address() != null && !Objects.equals(user.getAddress(), request.address())) {
            user.setAddress(request.address());
            changed = true;
        }
        if (!changed) {
            return toResponse(user);
        }
        try {
            return toResponse(repository.saveAndFlush(user));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User is not updated", ex);
        }
    }

    private UserEntity findUserById(Long userId) {
        return repository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User is not found: " + userId
                ));
    }

//    Authentication
    @Transactional
    public UserDTO.LoginResponse login(UserDTO.Login request){
        UserEntity user = checkAuthentication(request.email(), request.password());
        user.setLastLoginAt(OffsetDateTime.now());
        repository.saveAndFlush(user);
        String refreshToken = refreshTokenService.issueFor(user);
        return jwtService.issue(toResponse(user), refreshToken);
    }

    public UserDTO.LoginResponse refresh(UserDTO.Refresh request) {
        RefreshTokenService.Rotation rotation = refreshTokenService.rotate(request.refreshToken());
        if (!rotation.valid()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }
        return jwtService.issue(toResponse(rotation.user()), rotation.refreshToken());
    }

    private UserEntity checkAuthentication(String email, String password){
        UserEntity user = repository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is not active");
        }
        return user;
    }

    private UserDTO.Response toResponse(UserEntity newUser) {
        return new UserDTO.Response(
                newUser.getId(),
                newUser.getFullName(),
                newUser.getEmail(),
                newUser.getPhone(),
                newUser.getRole(),
                newUser.getStatus(),
                newUser.getAddress(),
                newUser.getLastLoginAt(),
                newUser.getCreatedAt(),
                newUser.getUpdatedAt()
        );
    }
}
