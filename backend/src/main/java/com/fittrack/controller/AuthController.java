package com.fittrack.controller;

import com.fittrack.dto.AuthDtos.*;
import com.fittrack.security.CurrentUser;
import com.fittrack.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;
    private final CurrentUser currentUser;

    public AuthController(AuthService authService, CurrentUser currentUser) {
        this.authService = authService;
        this.currentUser = currentUser;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", "FitTrack - PowerFit Fitness Center API");
    }

    @PostMapping("/auth/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/auth/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerMember(request));
    }

    @GetMapping("/auth/me")
    public ResponseEntity<UserSummary> me() {
        return ResponseEntity.ok(authService.getCurrentUserSummary(currentUser.email()));
    }
}
