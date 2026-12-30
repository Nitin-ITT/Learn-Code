package com.knowledgehub.api.controller;

import com.knowledgehub.api.dto.AuthDtos.LoginRequest;
import com.knowledgehub.api.dto.AuthDtos.LoginResponse;
import com.knowledgehub.api.security.JwtService;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentication REST endpoints.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        UserContext user = authService.login(request.email(), request.password());
        String token = jwtService.generateToken(user);
        return new LoginResponse(token, user.userId(), user.name(), user.email(), user.mustChangePassword());
    }
}
