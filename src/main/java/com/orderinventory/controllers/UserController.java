package com.orderinventory.controllers;

import com.orderinventory.common.ApiResponse;
import com.orderinventory.dto.UserDTO;
import com.orderinventory.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserDTO.Response>>> get(){
        List<UserDTO.Response> results = service.get();
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Get users successfully",
                        results
                ));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserDTO.Response>> post(@Valid @RequestBody UserDTO.Create request){
        UserDTO.Response result = service.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/users/" + result.id()))
                .body(new ApiResponse<>(
                        "User created successfully",
                        result
                ));
    }

    @PatchMapping("/{userId}")
    @PreAuthorize("@access.canUpdateUser(#userId, authentication)")
    public ResponseEntity<ApiResponse<UserDTO.Response>> patch(@Valid @RequestBody UserDTO.Update request, @PathVariable Long userId){
        UserDTO.Response result = service.update(request, userId);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "User updated successfully",
                        result
                ));
    }

//    Authentication
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<UserDTO.LoginResponse>> login(@Valid @RequestBody UserDTO.Login request){
        UserDTO.LoginResponse result = service.login(request);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "User logged successfully",
                        result
                ));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<UserDTO.LoginResponse>> refresh(@Valid @RequestBody UserDTO.Refresh request) {
        UserDTO.LoginResponse result = service.refresh(request);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ApiResponse<>("Token refreshed successfully", result));
    }
}
