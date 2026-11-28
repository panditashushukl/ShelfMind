package com.shuklaji.backend.auth.controller;

import com.shuklaji.backend.auth.dto.request.RefreshTokenRequest;
import com.shuklaji.backend.auth.dto.request.SignUpRequest;
import com.shuklaji.backend.auth.dto.request.SigningRequest;
import com.shuklaji.backend.auth.dto.response.JwtAuthenticationResponse;
import com.shuklaji.backend.auth.dto.response.RefreshTokenResponse;
import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.auth.service.AuthenticationService;
import com.shuklaji.backend.auth.service.RefreshTokenService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private AuthenticationService authenticationService;
    private RefreshTokenService refreshTokenService;

    @Autowired
    public void setAuthenticationService(AuthenticationService authenticationService, RefreshTokenService refreshTokenService) {
        this.authenticationService = authenticationService;
        this.refreshTokenService = refreshTokenService;
    }

    @PreAuthorize("hasAuthority('USER')")
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(Principal principal) {
        if (principal != null) {
            Authentication authentication = (Authentication) principal;
            User user = (User) authentication.getPrincipal();

            Map<String, Object> response = new HashMap<>();
            response.put("username", user.getUsername());
            response.put("fullName", user.getFullName());
            response.put("firstName", user.getFirstName());
            response.put("lastName", user.getLastName());
            response.put("userId", user.getId());

            if (user.getGithubId() != null) {
                response.put("githubId", user.getGithubId());
            }

            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User is not authenticated");
        }
    }

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@Valid @RequestBody SignUpRequest request) {
        try {
            JwtAuthenticationResponse response = authenticationService.signup(request);
            return ResponseEntity.accepted().body(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "User with email '" + request.getEmail() + "' already exists"));
        }
    }

    @PatchMapping({"", "/profile"})
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<?> updateUser(
            @AuthenticationPrincipal User currentUser,
            @RequestBody SignUpRequest updatedUserData) {
        if (currentUser == null || currentUser.getEmail() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        User updatedUser = authenticationService.updateUser(currentUser.getEmail(), updatedUserData);
        return ResponseEntity.ok(Map.of(
                "id", updatedUser.getId(),
                "email", updatedUser.getEmail(),
                "firstName", updatedUser.getFirstName() != null ? updatedUser.getFirstName() : "",
                "lastName", updatedUser.getLastName() != null ? updatedUser.getLastName() : ""
        ));
    }

    @PostMapping("/signin")
    public ResponseEntity<JwtAuthenticationResponse> signing(@Valid @RequestBody SigningRequest request) {
        return ResponseEntity.ok(authenticationService.signing(request));
    }

    @PostMapping({"/refresh", "/refreshToken"})
    public ResponseEntity<RefreshTokenResponse> refreshToken(@RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(refreshTokenService.generateNewToken(request));
    }
}
