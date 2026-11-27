package com.orderinventory.services;

import com.orderinventory.dto.UserDTO;
import com.orderinventory.models.ProductEntity;
import com.orderinventory.models.UserEntity;
import com.orderinventory.repositorys.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class UserService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserDTO.Response> get(){
        List<UserEntity> results = repository.findAll();
        List<UserDTO.Response> users = results.stream()
                .map(this::toResponse)
                .toList();
        return users;
    }

    @Transactional
    public UserDTO.Response create(UserDTO.Create request){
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
